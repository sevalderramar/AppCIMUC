# APK final — Wikipedia en español (2026-12-03)

## Origen
- Commit de origen: `09a45ba` (local, sin push) — `fix(android): consulta contexto de material en español desde Wikipedia`
  (amend de 3bcab7e; incluye el texto «MDF» en tarjeta y README).
- Build: `.\gradlew.bat :app:assembleRelease -PparticipacionReleaseUrl=http://10.0.2.2:8082/`, fuentes sin cambios
  respecto a 09a45ba. versionName 1.0, versionCode 1. Compilado 2026-12-03 23:16 (hora local).
- **SHA-256 APK final:** `073C7E364226F12311BBAC2A93DFAB762E4A50F7F1D253BC1A2329935B2EBE8C`
- apksigner verify: OK, solo esquema v2, 1 firmante, certificado SHA-256 `68d06530…04ee5a`.
  `verificarFirmaRelease` se ejecuta en `preReleaseBuild`: BUILD SUCCESSFUL.
- Los APK anteriores (45DC26E2…CAB8, sin URL de participación) quedan descartados.

## Artículo
`Tablero_de_fibra_de_densidad_media` (type=standard, lang=es, HTTP 200). `Particle_board` no tiene artículo propio
en es (langlink = sección `Madera#Aglomerados o conglomerados`); `Tablero_aglomerado`, `Tablero_de_partículas` y
`Aglomerado_(madera)` dan 404. Tarjeta y README dicen «tablero de fibra de densidad media (MDF)».

## Pruebas JVM
86 tests, 0 fallos/errores/omitidos. JaCoCo líneas 929/989 = 93,93 % (umbral 80 %), verificación OK.

## Emulador (Pixel_8, API 37, emulator-5554)
Se levantaron Docker Desktop, PostgreSQL (contenedores ya existentes), Catálogo :8081 y Participación :8082
(esta última contra la base principal `appcimuc_participacion`, no la `_test`).
La instalación inicial falló por firma distinta (INSTALL_FAILED_UPDATE_INCOMPATIBLE); se desinstaló la versión
previa del emulador (datos de demostración) y se instaló el release.

1. Detalle de «Materiales reciclados» → Consultar: título «Tablero de fibra de densidad media», extracto en español
   (`03-resultado-es.png`). La tarjeta indica «Contenido en español (es)».
2. «Materiales reciclados» no acepta postulaciones (sin cupos), por lo que el CRUD se probó en «Diseño de mezclas».
3. Crear: «Prueba APK Final» (datos ficticios, `@example.test`) → registro `51189f89-f565-423b-a179-1a0ce0ad2929`.
4. Consultar: PENDIENTE, versión 0. Editar institución → versión 1. Cancelar → CANCELADA, versión 2.
   Eliminar (solo permitido tras cancelar) → «Solicitud eliminada del backend académico local»; el listado queda con 1
   solicitud, la preexistente «Prueba Textos UI» (`832f53e6…`), sin tocar.
Capturas y volcados UI numerados en esta carpeta. No son pruebas instrumentadas.

## Pendiente / límites
- Sin verificación SQL directa del borrado; se confirma por la respuesta y el listado de la app.
- Docker, Catálogo y Participación y el emulador quedaron en ejecución.
- El título «MDF» describe un artículo distinto del aglomerado original del caso: decisión del equipo.