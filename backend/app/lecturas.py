import time
from flask import Blueprint, g, jsonify
from .auth import require_auth
from .db import get_db
from .errors import ApiError
from .validation import body, text, pagination

bp = Blueprint("lecturas", __name__, url_prefix="/api/lecturas")

@bp.post("")
@require_auth
def create():
    data = body(["contenido"])
    contenido = text(data, "contenido", 1, 4096, trim=False)
    db = get_db()
    with db:
        result = db.execute("INSERT INTO lecturas(usuario_id,contenido,creado_en) VALUES(?,?,?)",
                            (g.user["id"], contenido, int(time.time())))
    row = db.execute("SELECT * FROM lecturas WHERE id=?", (result.lastrowid,)).fetchone()
    return jsonify(lectura=dict(row)), 201

@bp.get("")
@require_auth
def list_all():
    limit, offset = pagination()
    db = get_db()
    rows = db.execute("SELECT * FROM lecturas WHERE usuario_id=? ORDER BY creado_en DESC,id DESC LIMIT ? OFFSET ?",
                      (g.user["id"], limit, offset)).fetchall()
    total = db.execute("SELECT count(*) FROM lecturas WHERE usuario_id=?", (g.user["id"],)).fetchone()[0]
    return jsonify(lecturas=[dict(row) for row in rows], total=total, limit=limit, offset=offset)

def owned_reading(id):
    # No se acepta usuario_id enviado por el cliente: la identidad viene del token.
    if id > 9_223_372_036_854_775_807:
        raise ApiError(404, "no_encontrado", "La lectura no existe.")
    row = get_db().execute("SELECT * FROM lecturas WHERE id=? AND usuario_id=?", (id, g.user["id"])).fetchone()
    if row is None:
        raise ApiError(404, "no_encontrado", "La lectura no existe.")
    return row

@bp.get("/<int:id>")
@require_auth
def detail(id):
    return jsonify(lectura=dict(owned_reading(id)))

@bp.delete("/<int:id>")
@require_auth
def delete(id):
    owned_reading(id)
    db = get_db()
    with db:
        db.execute("DELETE FROM lecturas WHERE id=? AND usuario_id=?", (id, g.user["id"]))
    return "", 204
