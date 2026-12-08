import os
import sqlite3
from pathlib import Path
from flask import Flask, jsonify
from werkzeug.exceptions import HTTPException
from werkzeug.security import generate_password_hash
from . import db, auth, lecturas, tienda
from .errors import ApiError

def create_app(config=None):
    app = Flask(__name__)
    default_db = Path(__file__).resolve().parent.parent / "data" / "aleyleo.sqlite3"
    app.config.from_mapping(
        DATABASE=os.environ.get("ALEYLEO_DATABASE", str(default_db)),
        MAX_CONTENT_LENGTH=64 * 1024,
        SESSION_TTL_SECONDS=24 * 60 * 60,
        ADMIN_MAIL=os.environ.get("ALEYLEO_ADMIN_MAIL", "admin@example.invalid").strip().lower(),
        ADMIN_PASSWORD=os.environ.get("ALEYLEO_ADMIN_PASSWORD", "AleLeoSoloDemo2026"),
        DUMMY_HASH=generate_password_hash("dummy-password", method="pbkdf2:sha256:600000"),
    )
    if config:
        app.config.update(config)
    Path(app.config["DATABASE"]).parent.mkdir(parents=True, exist_ok=True)
    app.teardown_appcontext(db.close_db)
    with app.app_context():
        db.init_db()
    app.register_blueprint(auth.bp)
    app.register_blueprint(lecturas.bp)
    app.register_blueprint(tienda.bp)

    @app.get("/api/health")
    def health():
        db.get_db().execute("SELECT count(*) FROM usuarios").fetchone()
        return jsonify(status="ok", servicio="ALEyLEO", database="sqlite")

    @app.errorhandler(ApiError)
    def api_error(error):
        return jsonify(error={"codigo": error.code, "mensaje": error.message}), error.status

    @app.errorhandler(HTTPException)
    def http_error(error):
        messages = {404: "Ruta no encontrada.", 405: "Método no permitido.", 413: "El cuerpo supera el límite de 64 KiB."}
        # Conserva cabeceras HTTP como Allow al reemplazar el cuerpo por JSON.
        response = error.get_response()
        response.data = app.json.dumps({"error": {"codigo": f"http_{error.code}",
                                                  "mensaje": messages.get(error.code, "Solicitud inválida.")}})
        response.content_type = "application/json"
        return response

    @app.errorhandler(sqlite3.Error)
    def database_error(error):
        app.logger.exception("Error de persistencia")
        return jsonify(error={"codigo": "base_de_datos", "mensaje": "No se pudo completar la operación. Intenta nuevamente."}), 503

    @app.errorhandler(Exception)
    def unexpected_error(error):
        app.logger.exception("Error inesperado")
        return jsonify(error={"codigo": "interno", "mensaje": "Ocurrió un error interno."}), 500

    @app.after_request
    def no_cache(response):
        response.headers["Cache-Control"] = "no-store"
        response.headers["X-Content-Type-Options"] = "nosniff"
        return response

    return app
