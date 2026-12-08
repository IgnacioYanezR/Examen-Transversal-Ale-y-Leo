import re
import time
import uuid
from functools import wraps
from flask import Blueprint, g, jsonify
from .auth import require_auth
from .db import get_db
from .errors import ApiError
from .validation import body, text

bp = Blueprint("tienda", __name__, url_prefix="/api")
IMAGENES = {"Jarrón", "Canasto", "Telar", "Cuenco", "Aros", "Taza", "Macramé", "Tabla", "Pulsera", "Bandeja"}

def admin():
    if not g.user["es_admin"]:
        raise ApiError(403, "prohibido", "Solo un administrador puede modificar productos.")

def transaction(view):
    @wraps(view)
    def wrapped(*args, **kwargs):
        db = get_db()
        with db:
            db.execute("BEGIN IMMEDIATE")
            return view(*args, **kwargs)
    return wrapped

def product(code):
    row = get_db().execute("SELECT * FROM productos WHERE codigo=?", (code,)).fetchone()
    if row is None:
        raise ApiError(404, "no_encontrado", "El producto no existe.")
    return row

def integer(data, key, minimum, maximum):
    value = data.get(key)
    if type(value) is not int or not minimum <= value <= maximum:
        raise ApiError(400, "validacion", f"{key} debe ser entero entre {minimum} y {maximum}.")
    return value

def product_data():
    data = body(["codigo", "nombre", "categoria", "descripcion", "precio", "imagenNombre", "stock"])
    result = {"codigo": text(data, "codigo", 2, 30), "nombre": text(data, "nombre", 2, 100),
              "categoria": text(data, "categoria", 2, 50), "descripcion": text(data, "descripcion", 5, 1000),
              "precio": integer(data, "precio", 1, 100000000), "stock": integer(data, "stock", 0, 1000000),
              "imagenNombre": text(data, "imagenNombre", 1, 30)}
    if not re.fullmatch(r"[A-Z0-9][A-Z0-9_-]{1,29}", result["codigo"]) or result["imagenNombre"] not in IMAGENES:
        raise ApiError(400, "validacion", "Código o ilustración no válidos.")
    return result

@bp.get("/productos")
@require_auth
def products():
    return jsonify(productos=[dict(r) for r in get_db().execute("SELECT * FROM productos ORDER BY codigo")])

@bp.post("/productos")
@require_auth
@transaction
def create_product():
    admin()
    p = product_data()
    db = get_db()
    if db.execute("SELECT 1 FROM productos WHERE codigo=?", (p["codigo"],)).fetchone():
        raise ApiError(409, "duplicado", "Ya existe un producto con ese código.")
    db.execute("INSERT INTO productos(codigo,nombre,categoria,descripcion,precio,imagenNombre,stock) VALUES(:codigo,:nombre,:categoria,:descripcion,:precio,:imagenNombre,:stock)", p)
    return jsonify(producto=p), 201

@bp.put("/productos/<code>")
@require_auth
@transaction
def update_product(code):
    admin()
    product(code)
    p = product_data()
    if p["codigo"] != code:
        raise ApiError(400, "codigo_inmutable", "No se puede cambiar el código del producto.")
    get_db().execute("UPDATE productos SET nombre=:nombre,categoria=:categoria,descripcion=:descripcion,precio=:precio,imagenNombre=:imagenNombre,stock=:stock WHERE codigo=:codigo", p)
    return jsonify(producto=p)

@bp.delete("/productos/<code>")
@require_auth
@transaction
def delete_product(code):
    admin()
    product(code)
    get_db().execute("DELETE FROM productos WHERE codigo=?", (code,))
    return "", 204

def favorites_data():
    return [dict(r) for r in get_db().execute("SELECT usuario_id AS usuarioId,codigo FROM favoritos WHERE usuario_id=? ORDER BY codigo", (g.user["id"],))]

@bp.get("/favoritos")
@require_auth
def favorites():
    return jsonify(favoritos=favorites_data())

@bp.post("/favoritos/<code>")
@require_auth
@transaction
def toggle_favorite(code):
    product(code)
    db = get_db()
    if db.execute("SELECT 1 FROM favoritos WHERE usuario_id=? AND codigo=?", (g.user["id"], code)).fetchone():
        db.execute("DELETE FROM favoritos WHERE usuario_id=? AND codigo=?", (g.user["id"], code))
    else:
        db.execute("INSERT INTO favoritos(usuario_id,codigo) VALUES(?,?)", (g.user["id"], code))
    return jsonify(favoritos=favorites_data())

def cart_data():
    return [dict(r) for r in get_db().execute("SELECT usuario_id AS usuarioId,codigo,cantidad FROM carrito WHERE usuario_id=? ORDER BY codigo", (g.user["id"],))]

@bp.get("/carrito")
@require_auth
def cart():
    return jsonify(carrito=cart_data())

@bp.post("/carrito/<code>")
@require_auth
@transaction
def change_quantity(code):
    p = product(code)
    change = integer(body(["cambio"]), "cambio", -1, 1)
    if change == 0:
        raise ApiError(400, "cantidad", "El cambio debe ser +1 o -1.")
    db = get_db()
    row = db.execute("SELECT cantidad FROM carrito WHERE usuario_id=? AND codigo=?", (g.user["id"], code)).fetchone()
    quantity = (row[0] if row else 0) + change
    if quantity > 99 or (change > 0 and quantity > p["stock"]):
        raise ApiError(400, "stock", "No hay existencias suficientes o se supera el máximo de 99 unidades.")
    if quantity <= 0:
        db.execute("DELETE FROM carrito WHERE usuario_id=? AND codigo=?", (g.user["id"], code))
    else:
        db.execute("INSERT INTO carrito(usuario_id,codigo,cantidad) VALUES(?,?,?) ON CONFLICT(usuario_id,codigo) DO UPDATE SET cantidad=excluded.cantidad", (g.user["id"], code, quantity))
    return jsonify(carrito=cart_data())

@bp.delete("/carrito/<code>")
@require_auth
@transaction
def remove_item(code):
    get_db().execute("DELETE FROM carrito WHERE usuario_id=? AND codigo=?", (g.user["id"], code))
    return jsonify(carrito=cart_data())

def order_data(row):
    pedido = {k: row[k] for k in ("id", "token", "fecha", "destinatario", "direccion", "total")}
    pedido["usuarioId"] = row["usuario_id"]
    lines = get_db().execute("SELECT pedido_id AS pedidoId,codigo,nombre,precio,cantidad FROM lineas_pedido WHERE pedido_id=? ORDER BY codigo", (row["id"],))
    return {"pedido": pedido, "lineas": [dict(r) for r in lines]}

@bp.get("/pedidos")
@require_auth
def orders():
    rows = get_db().execute("SELECT * FROM pedidos WHERE usuario_id=? ORDER BY fecha DESC,id DESC", (g.user["id"],)).fetchall()
    return jsonify(pedidos=[order_data(r) for r in rows])

@bp.get("/pedidos/<token>")
@require_auth
def order_detail(token):
    row = get_db().execute("SELECT * FROM pedidos WHERE token=?", (token,)).fetchone()
    if row is None or (row["usuario_id"] != g.user["id"] and not g.user["es_admin"]):
        raise ApiError(404, "no_encontrado", "La solicitud no existe o no pertenece a tu cuenta.")
    return jsonify(solicitud=order_data(row))

@bp.post("/pedidos")
@require_auth
@transaction
def checkout():
    data = body(["destinatario", "direccion", "requestId"])
    name = text(data, "destinatario", 2, 100)
    address = text(data, "direccion", 8, 250)
    request_id = text(data, "requestId", 36, 36)
    try:
        if str(uuid.UUID(request_id)) != request_id:
            raise ValueError()
    except ValueError:
        raise ApiError(400, "validacion", "requestId debe ser un UUID válido.")
    db = get_db()
    previous = db.execute("SELECT * FROM pedidos WHERE usuario_id=? AND request_id=?", (g.user["id"], request_id)).fetchone()
    if previous:
        if previous["destinatario"] != name or previous["direccion"] != address:
            raise ApiError(409, "reintento_distinto", "El reintento debe conservar destinatario y dirección.")
        return jsonify(solicitud=order_data(previous), carrito=cart_data()), 200
    items = db.execute("SELECT p.*,c.cantidad FROM carrito c JOIN productos p ON p.codigo=c.codigo WHERE c.usuario_id=? ORDER BY p.codigo", (g.user["id"],)).fetchall()
    if not items:
        raise ApiError(400, "carrito_vacio", "Agrega una artesanía antes de comprar.")
    if any(r["cantidad"] > r["stock"] for r in items):
        raise ApiError(400, "stock", "Revisa las existencias del carrito antes de confirmar.")
    total = sum(r["precio"] * r["cantidad"] for r in items)
    result = db.execute("INSERT INTO pedidos(usuario_id,token,fecha,destinatario,direccion,total,request_id) VALUES(?,?,?,?,?,?,?)",
                        (g.user["id"], str(uuid.uuid4()), int(time.time() * 1000), name, address, total, request_id))
    order_id = result.lastrowid
    db.executemany("INSERT INTO lineas_pedido(pedido_id,codigo,nombre,precio,cantidad) VALUES(?,?,?,?,?)",
                   [(order_id, r["codigo"], r["nombre"], r["precio"], r["cantidad"]) for r in items])
    db.execute("DELETE FROM carrito WHERE usuario_id=?", (g.user["id"],))
    return jsonify(solicitud=order_data(db.execute("SELECT * FROM pedidos WHERE id=?", (order_id,)).fetchone()), carrito=cart_data()), 201
