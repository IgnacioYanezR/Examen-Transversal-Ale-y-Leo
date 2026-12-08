import sqlite3
import json
import time
from pathlib import Path
from flask import current_app, g
from werkzeug.security import generate_password_hash

def get_db():
    if "db" not in g:
        g.db = sqlite3.connect(current_app.config["DATABASE"], timeout=10)
        g.db.row_factory = sqlite3.Row
        g.db.execute("PRAGMA foreign_keys = ON")
    return g.db

def close_db(error=None):
    db = g.pop("db", None)
    if db is not None:
        db.close()

def init_db():
    # IF NOT EXISTS permite reiniciar sin borrar usuarios ni lecturas.
    db = get_db()
    db.executescript(Path(__file__).with_name("schema.sql").read_text(encoding="utf-8"))
    with db:
        db.execute("BEGIN IMMEDIATE")
        columns = {row[1] for row in db.execute("PRAGMA table_info(usuarios)")}
        if "es_admin" not in columns:
            db.execute("ALTER TABLE usuarios ADD COLUMN es_admin INTEGER NOT NULL DEFAULT 0")
        if not db.execute("SELECT 1 FROM ajustes WHERE clave='catalogo_inicial'").fetchone():
            products = json.loads(Path(__file__).with_name("catalogo.json").read_text(encoding="utf-8"))
            for p in products:
                db.execute("INSERT INTO productos(codigo,nombre,categoria,descripcion,precio,imagenNombre,stock) VALUES (?,?,?,?,?,?,?)",
                           tuple(p[k] for k in ("codigo", "nombre", "categoria", "descripcion", "precio", "imagenNombre", "stock")))
            db.execute("INSERT INTO ajustes(clave,valor) VALUES('catalogo_inicial','1')")
        if not db.execute("SELECT 1 FROM ajustes WHERE clave='admin_inicial'").fetchone():
            mail = current_app.config["ADMIN_MAIL"]
            suffix = 1
            while db.execute("SELECT 1 FROM usuarios WHERE mail=?", (mail,)).fetchone():
                mail = f"admin{suffix}@aleyleo.local"
                suffix += 1
            db.execute("INSERT INTO usuarios(nombre,mail,password_hash,creado_en,es_admin) VALUES(?,?,?,?,1)",
                       ("Administrador", mail, generate_password_hash(current_app.config["ADMIN_PASSWORD"], method="pbkdf2:sha256:600000"), int(time.time())))
            db.execute("INSERT INTO ajustes(clave,valor) VALUES('admin_inicial',?)", (mail,))
