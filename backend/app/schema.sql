CREATE TABLE IF NOT EXISTS usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL CHECK(length(nombre) BETWEEN 2 AND 80),
    mail TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    creado_en INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS sesiones (
    token_hash TEXT PRIMARY KEY,
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    expira_en INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sesiones_usuario ON sesiones(usuario_id);
CREATE TABLE IF NOT EXISTS lecturas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    contenido TEXT NOT NULL CHECK(length(contenido) BETWEEN 1 AND 4096),
    creado_en INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_lecturas_usuario_fecha ON lecturas(usuario_id, creado_en DESC, id DESC);
CREATE TABLE IF NOT EXISTS ajustes (clave TEXT PRIMARY KEY, valor TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS productos (
    codigo TEXT PRIMARY KEY, nombre TEXT NOT NULL, categoria TEXT NOT NULL, descripcion TEXT NOT NULL,
    precio INTEGER NOT NULL CHECK(precio BETWEEN 1 AND 100000000), imagenNombre TEXT NOT NULL,
    stock INTEGER NOT NULL CHECK(stock BETWEEN 0 AND 1000000)
);
CREATE TABLE IF NOT EXISTS favoritos (
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    codigo TEXT NOT NULL REFERENCES productos(codigo) ON DELETE CASCADE,
    PRIMARY KEY(usuario_id,codigo)
);
CREATE TABLE IF NOT EXISTS carrito (
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    codigo TEXT NOT NULL REFERENCES productos(codigo) ON DELETE CASCADE,
    cantidad INTEGER NOT NULL CHECK(cantidad BETWEEN 1 AND 99), PRIMARY KEY(usuario_id,codigo)
);
CREATE TABLE IF NOT EXISTS pedidos (
    id INTEGER PRIMARY KEY AUTOINCREMENT, usuario_id INTEGER NOT NULL REFERENCES usuarios(id),
    token TEXT NOT NULL UNIQUE, fecha INTEGER NOT NULL, destinatario TEXT NOT NULL, direccion TEXT NOT NULL,
    total INTEGER NOT NULL, request_id TEXT NOT NULL, UNIQUE(usuario_id,request_id)
);
CREATE TABLE IF NOT EXISTS lineas_pedido (
    pedido_id INTEGER NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE, codigo TEXT NOT NULL,
    nombre TEXT NOT NULL, precio INTEGER NOT NULL, cantidad INTEGER NOT NULL, PRIMARY KEY(pedido_id,codigo)
);
CREATE INDEX IF NOT EXISTS idx_pedidos_usuario ON pedidos(usuario_id,fecha DESC,id DESC);
