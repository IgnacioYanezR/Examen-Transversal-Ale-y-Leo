import re
from flask import request
from .errors import ApiError

def body(allowed, required=None):
    if not request.is_json:
        raise ApiError(415, "content_type", "Usa Content-Type: application/json.")
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        raise ApiError(400, "json_invalido", "El cuerpo debe ser un objeto JSON válido.")
    if set(data) - set(allowed):
        raise ApiError(400, "campos_desconocidos", "El cuerpo contiene campos no admitidos.")
    if set(required if required is not None else allowed) - set(data):
        raise ApiError(400, "campos_faltantes", "Faltan campos obligatorios.")
    return data

def text(data, key, minimum, maximum, trim=True):
    value = data.get(key)
    if not isinstance(value, str):
        raise ApiError(400, "validacion", f"{key} debe ser texto.")
    value = value.strip() if trim else value
    if not minimum <= len(value) <= maximum or not value.strip():
        raise ApiError(400, "validacion", f"{key} debe tener entre {minimum} y {maximum} caracteres.")
    return value

def email(data):
    value = text(data, "mail", 3, 254).lower()
    if not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", value):
        raise ApiError(400, "validacion", "Ingresa un correo electrónico válido.")
    return value

def pagination():
    try:
        limit = int(request.args.get("limit", "20"))
        offset = int(request.args.get("offset", "0"))
    except ValueError:
        raise ApiError(400, "paginacion", "limit y offset deben ser números enteros.")
    if not 1 <= limit <= 100 or not 0 <= offset <= 1_000_000:
        raise ApiError(400, "paginacion", "limit: 1 a 100; offset: 0 a 1000000.")
    return limit, offset
