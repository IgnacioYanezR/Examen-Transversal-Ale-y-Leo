"""Prueba reproducible contra un servidor HTTP real y una base temporal."""
import json
import os
from pathlib import Path
import socket
import subprocess
import sys
import tempfile
import time
import uuid
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


def main():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    with tempfile.TemporaryDirectory() as temp:
        env = dict(os.environ, PORT=str(port), ALEYLEO_HOST="127.0.0.1", ALEYLEO_DATABASE=str(Path(temp) / "smoke.sqlite3"))
        with open(Path(temp) / "server.log", "w+", encoding="utf-8") as log:
            process = subprocess.Popen([sys.executable, "run.py"], cwd=Path(__file__).parent,
                                       env=env, stdout=log, stderr=log)
            try:
                base = f"http://127.0.0.1:{port}/api"

                def request(method, path, data=None, token=None):
                    headers = {"Content-Type": "application/json"}
                    if token:
                        headers["Authorization"] = "Bearer " + token
                    req = Request(base + path, data=json.dumps(data).encode() if data is not None else None,
                                  headers=headers, method=method)
                    try:
                        response = urlopen(req, timeout=5)
                    except HTTPError as error:
                        response = error
                    with response:
                        raw = response.read()
                        return response.status, json.loads(raw) if raw else None

                for attempt in range(120):
                    try:
                        if request("GET", "/health")[0] == 200:
                            break
                    except (URLError, TimeoutError):
                        pass
                    if process.poll() is not None:
                        raise RuntimeError("El servidor terminó antes de iniciar.")
                    time.sleep(0.25)
                else:
                    raise RuntimeError("El servidor no respondió.")

                assert request("POST", "/auth/registro", {"nombre": "Prueba HTTP", "mail": "http@example.com", "password": "Password123"})[0] == 201
                status, login = request("POST", "/auth/login", {"mail": "http@example.com", "password": "Password123"})
                assert status == 200
                token = login["token"]
                assert request("GET", "/usuarios/me", token=token)[0] == 200
                status, saved = request("POST", "/lecturas", {"contenido": "ALEyLEO HTTP"}, token)
                assert status == 201
                assert request("GET", "/lecturas", token=token)[1]["total"] == 1
                assert request("GET", f"/lecturas/{saved['lectura']['id']}", token=token)[0] == 200
                assert request("DELETE", f"/lecturas/{saved['lectura']['id']}", token=token)[0] == 204
                status, admin = request("POST", "/auth/login", {"mail": "admin@example.invalid", "password": "AleLeoSoloDemo2026"})
                assert status == 200 and admin["usuario"]["esAdmin"]
                product = {"codigo": "HTTP-01", "nombre": "Prueba HTTP", "categoria": "Prueba", "descripcion": "Producto HTTP real", "precio": 1234, "stock": 2, "imagenNombre": "Jarrón"}
                assert request("POST", "/productos", product, token)[0] == 403
                assert request("POST", "/productos", product, admin["token"])[0] == 201
                assert request("GET", "/productos", token=token)[0] == 200
                assert request("POST", "/favoritos/HTTP-01", token=token)[1]["favoritos"][0]["codigo"] == "HTTP-01"
                assert request("POST", "/carrito/HTTP-01", {"cambio": 1}, token)[0] == 200
                checkout = {"destinatario": "Prueba HTTP", "direccion": "Calle Prueba 123", "requestId": str(uuid.uuid4())}
                status, order = request("POST", "/pedidos", checkout, token)
                assert status == 201 and order["solicitud"]["pedido"]["total"] == 1234
                assert request("POST", "/pedidos", checkout, token)[1] == order
                assert request("GET", "/carrito", token=token)[1]["carrito"] == []
                second = request("POST", "/auth/login", {"mail": "http@example.com", "password": "Password123"})[1]["token"]
                order_path = "/pedidos/" + order["solicitud"]["pedido"]["token"]
                assert request("GET", order_path, token=second)[1]["solicitud"] == order["solicitud"]
                assert request("DELETE", "/productos/HTTP-01", token=admin["token"])[0] == 204
                assert request("GET", order_path, token=second)[1]["solicitud"] == order["solicitud"]
                assert request("POST", "/auth/logout", token=token)[0] == 204
                assert request("GET", "/usuarios/me", token=token)[0] == 401
                print("OK: HTTP real; autenticación, perfil, lecturas, roles, productos, favoritos, carrito, solicitud compartida, reintento sin duplicados, detalle histórico y logout.")
            except Exception:
                log.flush()
                log.seek(0)
                print(log.read(), file=sys.stderr)
                raise
            finally:
                process.terminate()
                try:
                    process.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=5)


if __name__ == "__main__":
    main()
