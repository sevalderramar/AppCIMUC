CREATE TABLE proyecto_referencia (
    id VARCHAR(80) PRIMARY KEY,
    titulo VARCHAR(200) NOT NULL,
    acepta_postulaciones BOOLEAN,
    cupos_disponibles INTEGER,
    CONSTRAINT proyecto_id_no_vacio CHECK (length(trim(id)) > 0),
    CONSTRAINT proyecto_titulo_no_vacio CHECK (length(trim(titulo)) > 0),
    CONSTRAINT proyecto_cupos_no_negativos CHECK (cupos_disponibles >= 0)
);
