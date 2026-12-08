import hashlib
import secrets
import sqlite3
import time
from functools import wraps
from flask import Blueprint, current_app, g, jsonify, request
from werkzeug.security import generate_password_hash, check_password_hash
from .db import get_db
from .errors import ApiError
from .validation import body, text, email

bp = Blueprint("auth", __name__, url_prefix="/api")

def public_user(row):
    return {**{key: row[key] for key in ("id", "nombre", "mail", "creado_en")}, "esAdmin": bool(row["es_admin"])}

def token_hash(token):
    return hashlib.sha256(token.encode("utf-8")).hexdigest()

def require_auth(view):
    @wraps(view)
    def wrapped(*args, **kwargs):
        header = request.headers.get("Authorization", "")
        parts = header.split()
        if len(parts) != 2 or parts[0].lower() != "bearer" or len(parts[1]) > 256:
            raise ApiError(401, "no_autorizado", "Se requiere un token Bearer válido.")
        g.token_hash = token_hash(parts[1])
        g.user = get_db().execute(
            "SELECT u.* FROM usuarios u JOIN sesiones s ON s.usuario_id=u.id "
            "WHERE s.token_hash=? AND s.expira_en>?", (g.token_hash, int(time.time()))
        ).fetchone()
        if g.user is None:
            raise ApiError(401, "no_autorizado", "La sesión no existe o expiró. Inicia sesión.")
        return view(*args, **kwargs)
    return wrapped

@bp.post("/auth/registro")
def register():
    data = body(["nombre", "mail", "password"])
    nombre = text(data, "nombre", 2, 80)
    mail = email(data)
    if mail == current_app.config["ADMIN_MAIL"] or mail.endswith("@aleyleo.local"):
        raise ApiError(400, "correo_reservado", "Este correo está reservado para administración.")
    password = text(data, "password", 8, 128, trim=False)
    password_hash = generate_password_hash(password, method="pbkdf2:sha256:600000")
    db = get_db()
    try:
        with db:
            result = db.execute("INSERT INTO usuarios(nombre,mail,password_hash,creado_en) VALUES(?,?,?,?)",
                                (nombre, mail, password_hash, int(time.time())))
    except sqlite3.IntegrityError:
        raise ApiError(409, "correo_duplicado", "Ya existe una cuenta con ese correo.")
    user = db.execute("SELECT * FROM usuarios WHERE id=?", (result.lastrowid,)).fetchone()
    return jsonify(usuario=public_user(user)), 201

@bp.post("/auth/login")
def login():
    data = body(["mail", "password"])
    mail = email(data)
    password = text(data, "password", 1, 128, trim=False)
    db = get_db()
    user = db.execute("SELECT * FROM usuarios WHERE mail=?", (mail,)).fetchone()
    # También calcula un hash cuando el correo no existe.
    candidate_hash = user["password_hash"] if user else current_app.config["DUMMY_HASH"]
    valid = check_password_hash(candidate_hash, password)
    if not user or not valid:
        raise ApiError(401, "credenciales_invalidas", "Credenciales inválidas.")
    token = secrets.token_urlsafe(32)
    expires = int(time.time()) + current_app.config["SESSION_TTL_SECONDS"]
    with db:
        db.execute("DELETE FROM sesiones WHERE expira_en<=?", (int(time.time()),))
        db.execute("INSERT INTO sesiones(token_hash,usuario_id,expira_en) VALUES(?,?,?)",
                   (token_hash(token), user["id"], expires))
    return jsonify(token=token, token_type="Bearer", expira_en=expires, usuario=public_user(user))

@bp.post("/auth/logout")
@require_auth
def logout():
    db = get_db()
    with db:
        db.execute("DELETE FROM sesiones WHERE token_hash=?", (g.token_hash,))
    return "", 204

@bp.get("/usuarios/me")
@require_auth
def me():
    return jsonify(usuario=public_user(g.user))

@bp.patch("/usuarios/me")
@bp.put("/usuarios/me")
@require_auth
def update_me():
    data = body(["nombre"])
    nombre = text(data, "nombre", 2, 80)
    db = get_db()
    with db:
        db.execute("UPDATE usuarios SET nombre=? WHERE id=?", (nombre, g.user["id"]))
    user = db.execute("SELECT * FROM usuarios WHERE id=?", (g.user["id"],)).fetchone()
    return jsonify(usuario=public_user(user))
