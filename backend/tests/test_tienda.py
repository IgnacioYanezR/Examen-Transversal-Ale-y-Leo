import sqlite3
import tempfile
import unittest
import uuid
from pathlib import Path
from contextlib import closing
from app import create_app


class TiendaTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.config = {"TESTING": True, "DATABASE": str(Path(self.temp.name) / "test.sqlite3")}
        self.app = create_app(self.config)
        self.client = self.app.test_client()

    def tearDown(self):
        self.temp.cleanup()

    def login(self, mail, password="Password123", client=None):
        response = (client or self.client).post("/api/auth/login", json={"mail": mail, "password": password})
        self.assertEqual(response.status_code, 200, response.json)
        return {"Authorization": "Bearer " + response.json["token"]}

    def user(self, mail="ana@example.com"):
        response = self.client.post("/api/auth/registro", json={"nombre": "Cliente", "mail": mail, "password": "Password123"})
        self.assertEqual(response.status_code, 201)
        self.assertFalse(response.json["usuario"]["esAdmin"])
        return self.login(mail)

    def admin(self):
        return self.login("admin@example.invalid", "AleLeoSoloDemo2026")

    def product(self, **changes):
        return dict({"codigo": "TEST-01", "nombre": "Producto prueba", "categoria": "Artesanía", "descripcion": "Descripción de prueba",
                     "precio": 10000, "stock": 2, "imagenNombre": "Jarrón"}, **changes)

    def checkout(self, headers, request_id=None, **changes):
        data = {"destinatario": "Ana Cliente", "direccion": "Calle Prueba 123, Santiago", "requestId": request_id or str(uuid.uuid4())}
        data.update(changes)
        return self.client.post("/api/pedidos", headers=headers, json=data)

    def test_admin_crud_and_client_forbidden(self):
        admin, user = self.admin(), self.user()
        p = self.product()
        self.assertEqual(self.client.get("/api/productos").status_code, 401)
        self.assertEqual(self.client.post("/api/productos", headers=user, json=p).status_code, 403)
        self.assertEqual(self.client.post("/api/productos", headers=admin, json=p).status_code, 201)
        self.assertEqual(self.client.post("/api/productos", headers=admin, json=p).status_code, 409)
        p["precio"] = 25000
        self.assertEqual(self.client.put("/api/productos/TEST-01", headers=user, json=p).status_code, 403)
        self.assertEqual(self.client.put("/api/productos/TEST-01", headers=admin, json=p).json["producto"]["precio"], 25000)
        self.assertEqual(self.client.delete("/api/productos/TEST-01", headers=user).status_code, 403)
        self.assertEqual(self.client.delete("/api/productos/TEST-01", headers=admin).status_code, 204)

    def test_product_validation(self):
        headers = self.admin()
        for change in ({"precio": 0}, {"precio": True}, {"precio": 100000001}, {"stock": -1}, {"stock": 1000001},
                       {"codigo": "../bad"}, {"imagenNombre": "bad"}, {"nombre": ""}, {"descripcion": "x"}):
            with self.subTest(change=change):
                self.assertEqual(self.client.post("/api/productos", headers=headers, json=self.product(**change)).status_code, 400)

    def test_favorites_and_cart_isolate_accounts(self):
        ana, leo = self.user(), self.user("leo@example.com")
        self.assertEqual(len(self.client.post("/api/favoritos/ART-001", headers=ana).json["favoritos"]), 1)
        self.assertEqual(self.client.get("/api/favoritos", headers=leo).json["favoritos"], [])
        self.assertEqual(self.client.post("/api/carrito/ART-001", headers=ana, json={"cambio": 1}).json["carrito"][0]["cantidad"], 1)
        self.assertEqual(self.client.get("/api/carrito", headers=leo).json["carrito"], [])
        self.assertEqual(self.client.post("/api/carrito/ART-001", headers=ana, json={"cambio": 0}).status_code, 400)
        self.assertEqual(self.client.post("/api/carrito/ART-001", headers=ana, json={"cambio": 1, "usuario_id": 9}).status_code, 400)
        self.assertEqual(self.client.delete("/api/carrito/ART-001", headers=ana).json["carrito"], [])
        self.assertEqual(self.client.post("/api/favoritos/ART-001", headers=ana).json["favoritos"], [])

    def test_stock_limits_and_failed_checkout_preserves_cart(self):
        admin, user = self.admin(), self.user()
        p = self.product(stock=1)
        self.client.post("/api/productos", headers=admin, json=p)
        self.assertEqual(self.client.post("/api/carrito/TEST-01", headers=user, json={"cambio": 1}).status_code, 200)
        self.assertEqual(self.client.post("/api/carrito/TEST-01", headers=user, json={"cambio": 1}).status_code, 400)
        p["stock"] = 0
        self.client.put("/api/productos/TEST-01", headers=admin, json=p)
        self.assertEqual(self.checkout(user).status_code, 400)
        self.assertEqual(len(self.client.get("/api/carrito", headers=user).json["carrito"]), 1)
        self.assertEqual(self.client.get("/api/pedidos", headers=user).json["pedidos"], [])

    def test_quantity_limit_99(self):
        admin, user = self.admin(), self.user()
        self.client.post("/api/productos", headers=admin, json=self.product(stock=100))
        for _ in range(99):
            self.assertEqual(self.client.post("/api/carrito/TEST-01", headers=user, json={"cambio": 1}).status_code, 200)
        self.assertEqual(self.client.post("/api/carrito/TEST-01", headers=user, json={"cambio": 1}).status_code, 400)

    def test_shared_order_authorization_snapshot_and_product_cleanup(self):
        ana, leo, admin = self.user(), self.user("leo@example.com"), self.admin()
        p = self.product()
        self.client.post("/api/productos", headers=admin, json=p)
        self.client.post("/api/carrito/TEST-01", headers=ana, json={"cambio": 1})
        response = self.checkout(ana)
        self.assertEqual(response.status_code, 201, response.json)
        order = response.json["solicitud"]
        self.assertEqual(order["pedido"]["total"], 10000)
        self.assertEqual(self.client.get("/api/carrito", headers=ana).json["carrito"], [])
        second_device = self.app.test_client()
        second_token = self.login("ana@example.com", client=second_device)
        path = "/api/pedidos/" + order["pedido"]["token"]
        self.assertEqual(second_device.get(path, headers=second_token).status_code, 200)
        self.assertEqual(self.client.get(path, headers=leo).status_code, 404)
        self.assertEqual(self.client.get(path, headers=admin).status_code, 200)
        self.client.post("/api/carrito/TEST-01", headers=leo, json={"cambio": 1})
        self.client.post("/api/favoritos/TEST-01", headers=leo)
        p.update(nombre="Otro nombre", precio=20000)
        self.client.put("/api/productos/TEST-01", headers=admin, json=p)
        self.client.delete("/api/productos/TEST-01", headers=admin)
        self.assertEqual(self.client.get("/api/carrito", headers=leo).json["carrito"], [])
        self.assertEqual(self.client.get("/api/favoritos", headers=leo).json["favoritos"], [])
        self.assertEqual(self.client.get(path, headers=ana).json["solicitud"], order)

    def test_checkout_retry_is_idempotent(self):
        user = self.user()
        self.client.post("/api/carrito/ART-001", headers=user, json={"cambio": 1})
        key = str(uuid.uuid4())
        first, second = self.checkout(user, key), self.checkout(user, key)
        self.assertEqual((first.status_code, second.status_code), (201, 200))
        self.assertEqual(first.json, second.json)
        self.assertEqual(len(self.client.get("/api/pedidos", headers=user).json["pedidos"]), 1)
        self.assertEqual(self.checkout(user, key, direccion="Otra dirección 123").status_code, 409)

    def test_checkout_validation_and_server_prices(self):
        user = self.user()
        self.assertEqual(self.checkout(user).status_code, 400)
        self.client.post("/api/carrito/ART-001", headers=user, json={"cambio": 1})
        self.assertEqual(self.checkout(user, total=1).status_code, 400)
        self.assertEqual(self.checkout(user, direccion="x").status_code, 400)
        self.assertEqual(self.checkout(user, request_id="bad").status_code, 400)
        self.assertEqual(self.checkout(user).json["solicitud"]["pedido"]["total"], 18990)

    def test_retry_does_not_erase_items_added_after_original_order(self):
        user = self.user()
        self.client.post("/api/carrito/ART-001", headers=user, json={"cambio": 1})
        key = str(uuid.uuid4())
        first = self.checkout(user, key).json["solicitud"]
        self.client.post("/api/carrito/ART-002", headers=user, json={"cambio": 1})
        retry = self.checkout(user, key)
        self.assertEqual(retry.status_code, 200)
        self.assertEqual(retry.json["solicitud"], first)
        self.assertEqual(retry.json["carrito"][0]["codigo"], "ART-002")
        self.assertEqual(len(self.client.get("/api/pedidos", headers=user).json["pedidos"]), 1)

    def test_seed_does_not_recreate_deleted_products_after_restart(self):
        admin = self.admin()
        self.client.delete("/api/productos/ART-001", headers=admin)
        restarted = create_app(self.config).test_client()
        products = restarted.get("/api/productos", headers=admin).json["productos"]
        self.assertEqual(len(products), 9)
        self.assertNotIn("ART-001", [p["codigo"] for p in products])

    def test_role_cannot_be_requested_and_profile_put_works(self):
        data = {"nombre": "Cliente", "mail": "x@example.com", "password": "Password123", "esAdmin": True}
        self.assertEqual(self.client.post("/api/auth/registro", json=data).status_code, 400)
        data.pop("esAdmin")
        data["mail"] = "admin1@aleyleo.local"
        self.assertEqual(self.client.post("/api/auth/registro", json=data).status_code, 400)
        user = self.user()
        response = self.client.put("/api/usuarios/me", headers=user, json={"nombre": "Nombre nuevo"})
        self.assertEqual(response.status_code, 200)
        self.assertFalse(response.json["usuario"]["esAdmin"])

    def test_legacy_database_migration_preserves_account_without_elevation(self):
        path = str(Path(self.temp.name) / "legacy.sqlite3")
        with closing(sqlite3.connect(path)) as db, db:
            db.execute("CREATE TABLE usuarios(id INTEGER PRIMARY KEY AUTOINCREMENT,nombre TEXT NOT NULL,mail TEXT NOT NULL UNIQUE,password_hash TEXT NOT NULL,creado_en INTEGER NOT NULL)")
            db.execute("INSERT INTO usuarios(nombre,mail,password_hash,creado_en) VALUES('Anterior','admin@example.invalid','existing-hash',1)")
        create_app({"TESTING": True, "DATABASE": path})
        with closing(sqlite3.connect(path)) as db:
            self.assertEqual(db.execute("SELECT password_hash,es_admin FROM usuarios WHERE mail='admin@example.invalid'").fetchone(), ("existing-hash", 0))
            self.assertEqual(db.execute("SELECT es_admin FROM usuarios WHERE mail='admin1@aleyleo.local'").fetchone()[0], 1)


if __name__ == "__main__":
    unittest.main()
