-- Esquema inicial de FarmaStock (version 1).
-- El precio se guarda en centimos (entero) para evitar errores de redondeo.
-- La ubicacion (Almacen 1, 2 o 3) no se guarda: se calcula a partir de la fecha de vencimiento.
CREATE TABLE medicamentos (
    id                INTEGER PRIMARY KEY,
    nombre            TEXT    NOT NULL CHECK (length(trim(nombre)) > 0),
    categoria         TEXT    NOT NULL CHECK (length(trim(categoria)) > 0),
    precio_centimos   INTEGER NOT NULL CHECK (precio_centimos >= 0),
    cantidad          INTEGER NOT NULL CHECK (cantidad >= 0),
    fecha_vencimiento TEXT    NOT NULL CHECK (date(fecha_vencimiento) IS NOT NULL AND date(fecha_vencimiento) = fecha_vencimiento)
);
CREATE INDEX idx_medicamentos_vencimiento ON medicamentos (fecha_vencimiento);
