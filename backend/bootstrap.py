"""Prepara el entorno Python del proyecto y arranca el servidor de demostración."""
from pathlib import Path
import os
import socket
import subprocess
import sys
import venv

def main():
    root = Path(__file__).resolve().parent
    environment = root / ".venv"
    python = environment / ("Scripts/python.exe" if os.name == "nt" else "bin/python")
    if not python.exists():
        print("Preparando Python para Ale y Leo...", flush=True)
        venv.EnvBuilder(with_pip=True).create(environment)
    subprocess.run([str(python), "-m", "pip", "install", "--disable-pip-version-check", "-r", str(root / "requirements-lock.txt")], check=True)
    if "--test" in sys.argv:
        subprocess.run([str(python), "-m", "unittest", "discover", "-s", "tests", "-v"], cwd=root, check=True)
        subprocess.run([str(python), "smoke_http.py"], cwd=root, check=True)
        return
    port = os.environ.get("PORT", "5000")
    print(f"\nAle y Leo: http://127.0.0.1:{port}/api/health", flush=True)
    print(f"Emulador Android: http://10.0.2.2:{port}", flush=True)
    try:
        for ip in sorted(set(socket.gethostbyname_ex(socket.gethostname())[2])):
            if not ip.startswith("127."):
                print(f"Posible dirección para el teléfono en la misma red: http://{ip}:{port}", flush=True)
    except OSError:
        pass
    print("Deja esta ventana abierta mientras usas la app. Ctrl+C detiene el servidor.", flush=True)
    subprocess.run([str(python), "run.py"], cwd=root, check=True)

if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nServidor detenido.")
    except subprocess.CalledProcessError as error:
        print("No se completó la preparación o ejecución. Revisa el error mostrado arriba.", file=sys.stderr)
        raise SystemExit(error.returncode)
