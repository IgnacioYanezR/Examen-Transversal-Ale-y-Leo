import sqlite3
import tempfile
import unittest
from contextlib import closing
from pathlib import Path
from unittest.mock import patch
from app import create_app

class ApiTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.db_path = str(Path(self.temp.name) / "test.sqlite3")
        self.config = {"TESTING": True, "DATABASE": self.db_path}
        self.app = create_app(self.config)
        self.client = self.app.test_client()

    def tearDown(self):
        self.temp.cleanup()

    def register(self, mail="ana@example.com"):
        return self.client.post("/api/auth/registro", json={"nombre": "Ana", "mail": mail, "password": "Password123"})

    def login(self, mail="ana@example.com"):
        return self.client.post("/api/auth/login", json={"mail": mail, "password": "Password123"})

    def authenticated(self, mail="ana@example.com"):
        self.assertEqual(self.register(mail).status_code, 201)
        response = self.login(mail)
        self.assertEqual(response.status_code, 200)
        return {"Authorization": "Bearer " + response.json["token"]}

    def test_registration_normalizes_email_and_does_not_expose_password(self):
        response = self.register(" ANA@EXAMPLE.COM ")
        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.json["usuario"]["mail"], "ana@example.com")
        self.assertNotIn("password", response.text)
        self.assertEqual(self.register().status_code, 409)
        with closing(sqlite3.connect(self.db_path)) as db, db:
            stored = db.execute("SELECT password_hash FROM usuarios WHERE mail='ana@example.com'").fetchone()[0]
        self.assertNotEqual(stored, "Password123")

    def test_registration_validation(self):
        for changes in ({"nombre": " "}, {"mail": "bad"}, {"password": "123"}, {"password": " " * 8},
                        {"nombre": 123}, {"mail": None}, {"password": "x" * 129}):
            with self.subTest(changes=changes):
                body = {"nombre": "Ana", "mail": "ana@example.com", "password": "Password123"}
                body.update(changes)
                self.assertEqual(self.client.post("/api/auth/registro", json=body).status_code, 400)

    def test_wrong_credentials_and_missing_token(self):
        self.register()
        for mail, password in [("ana@example.com", "wrong"), ("nobody@example.com", "Password123")]:
            response = self.client.post("/api/auth/login", json={"mail": mail, "password": password})
            self.assertEqual(response.status_code, 401)
        for header in ({}, {"Authorization": "Bearer invalid"}, {"Authorization": "Basic invalid"}):
            self.assertEqual(self.client.get("/api/usuarios/me", headers=header).status_code, 401)

    def test_profile_update(self):
        headers = self.authenticated()
        result = self.client.patch("/api/usuarios/me", headers=headers, json={"nombre": " Ana María "})
        self.assertEqual(result.status_code, 200)
        self.assertEqual(self.client.get("/api/usuarios/me", headers=headers).json["usuario"]["nombre"], "Ana María")
        self.assertEqual(self.client.patch("/api/usuarios/me", headers=headers, json={"nombre": ""}).status_code, 400)

    def test_session_survives_restart_and_logout_revokes_it(self):
        headers = self.authenticated()
        new_client = create_app(self.config).test_client()
        self.assertEqual(new_client.get("/api/usuarios/me", headers=headers).status_code, 200)
        self.assertEqual(new_client.post("/api/auth/logout", headers=headers).status_code, 204)
        self.assertEqual(self.client.get("/api/usuarios/me", headers=headers).status_code, 401)

    def test_expired_session(self):
        headers = self.authenticated()
        with closing(sqlite3.connect(self.db_path)) as db, db:
            db.execute("UPDATE sesiones SET expira_en=0")
        self.assertEqual(self.client.get("/api/lecturas", headers=headers).status_code, 401)

    def test_reading_create_list_detail_delete_and_persistence(self):
        headers = self.authenticated()
        content = "  ALEyLEO · QR de prueba\nhttps://example.com  "
        response = self.client.post("/api/lecturas", headers=headers, json={"contenido": content})
        self.assertEqual(response.status_code, 201)
        id = response.json["lectura"]["id"]
        new_client = create_app(self.config).test_client()
        result = new_client.get(f"/api/lecturas/{id}", headers=headers)
        self.assertEqual(result.json["lectura"]["contenido"], content)
        self.assertEqual(new_client.get("/api/lecturas", headers=headers).json["total"], 1)
        self.assertEqual(new_client.delete(f"/api/lecturas/{id}", headers=headers).status_code, 204)
        self.assertEqual(new_client.get(f"/api/lecturas/{id}", headers=headers).status_code, 404)

    def test_accounts_cannot_read_or_delete_each_others_readings(self):
        ana = self.authenticated()
        id = self.client.post("/api/lecturas", headers=ana, json={"contenido": "Privado"}).json["lectura"]["id"]
        leo = self.authenticated("leo@example.com")
        self.assertEqual(self.client.get("/api/lecturas", headers=leo).json["total"], 0)
        self.assertEqual(self.client.get(f"/api/lecturas/{id}", headers=leo).status_code, 404)
        self.assertEqual(self.client.delete(f"/api/lecturas/{id}", headers=leo).status_code, 404)
        self.assertEqual(self.client.get(f"/api/lecturas/{id}", headers=ana).status_code, 200)

    def test_reading_validation_and_owner_cannot_be_forged(self):
        headers = self.authenticated()
        for data in ({"contenido": ""}, {"contenido": " "}, {"contenido": 12}, {"contenido": "x" * 4097},
                     {"contenido": "test", "usuario_id": 2}):
            self.assertEqual(self.client.post("/api/lecturas", headers=headers, json=data).status_code, 400)
        self.assertEqual(self.client.post("/api/lecturas", headers=headers, json={"contenido": "x" * 4096}).status_code, 201)

    def test_pagination_order_and_validation(self):
        headers = self.authenticated()
        for value in ["Uno", "Dos", "Tres"]:
            self.client.post("/api/lecturas", headers=headers, json={"contenido": value})
        result = self.client.get("/api/lecturas?limit=1&offset=1", headers=headers)
        self.assertEqual(result.json["total"], 3)
        self.assertEqual(result.json["lecturas"][0]["contenido"], "Dos")
        for query in ["limit=0", "limit=101", "offset=-1", "limit=abc", "offset=1000001"]:
            self.assertEqual(self.client.get("/api/lecturas?" + query, headers=headers).status_code, 400)

    def test_errors_are_json_and_http_headers_preserved(self):
        cases = [self.client.get("/missing"), self.client.put("/api/health"),
                 self.client.post("/api/auth/registro", data="broken", content_type="application/json"),
                 self.client.post("/api/auth/registro", json=[]),
                 self.client.post("/api/auth/registro", json={}),
                 self.client.post("/api/auth/registro", data="text"),
                 self.client.post("/api/auth/registro", json={"nombre": "x" * 70000})]
        self.assertEqual([r.status_code for r in cases], [404, 405, 400, 400, 400, 415, 413])
        for response in cases:
            self.assertIn("error", response.json)
        self.assertIn("GET", cases[1].headers["Allow"])

    def test_database_error_does_not_leak_details(self):
        with patch("app.db.get_db", side_effect=sqlite3.OperationalError("private database path")):
            with self.assertLogs(self.app.logger, level="ERROR"):
                response = self.client.get("/api/health")
        self.assertEqual(response.status_code, 503)
        self.assertNotIn("private database path", response.text)

    def test_unexpected_error_is_sanitized(self):
        with patch("app.db.get_db", side_effect=RuntimeError("private detail")):
            with self.assertLogs(self.app.logger, level="ERROR"):
                response = self.client.get("/api/health")
        self.assertEqual(response.status_code, 500)
        self.assertNotIn("private detail", response.text)

    def test_extreme_id_and_sql_are_data(self):
        headers = self.authenticated()
        self.assertEqual(self.client.get("/api/lecturas/999999999999999999999", headers=headers).status_code, 404)
        value = "'; DROP TABLE usuarios; --"
        self.assertEqual(self.client.post("/api/lecturas", headers=headers, json={"contenido": value}).status_code, 201)
        self.assertEqual(self.client.get("/api/health").status_code, 200)

if __name__ == "__main__":
    unittest.main()
