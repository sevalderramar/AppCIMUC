-- Datos ficticios: mismos IDs, títulos y condiciones que CatalogoEjemplo de Android.
-- Una migración versionada: no se reinsertan ni sobrescriben en cada arranque.
INSERT INTO proyecto_referencia (id, titulo, acepta_postulaciones, cupos_disponibles)
VALUES
    ('proy-reciclaje', 'Materiales reciclados', FALSE, 0),
    ('proy-energia', 'Eficiencia de procesos', TRUE, 2),
    ('proy-mezclas', 'Diseño de mezclas', TRUE, 1);
