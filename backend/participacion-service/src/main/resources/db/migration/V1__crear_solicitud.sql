CREATE TABLE solicitud (
    id UUID PRIMARY KEY,
    proyecto_id VARCHAR(80) NOT NULL CHECK (length(trim(proyecto_id)) > 0),
    nombre VARCHAR(120) NOT NULL CHECK (length(trim(nombre)) > 0),
    correo VARCHAR(254) NOT NULL CHECK (length(trim(correo)) > 0),
    institucion VARCHAR(120) NOT NULL CHECK (length(trim(institucion)) > 0),
    motivacion VARCHAR(2000) NOT NULL CHECK (length(trim(motivacion)) > 0),
    estado VARCHAR(10) NOT NULL CHECK (estado IN ('PENDIENTE', 'CANCELADA')),
    creada_en TIMESTAMP WITH TIME ZONE NOT NULL,
    actualizada_en TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL CHECK (version >= 0),
    CONSTRAINT solicitud_fechas_ordenadas CHECK (actualizada_en >= creada_en)
);
CREATE INDEX solicitud_pagina ON solicitud (creada_en, id);
CREATE INDEX solicitud_proyecto_pagina ON solicitud (proyecto_id, creada_en, id);
