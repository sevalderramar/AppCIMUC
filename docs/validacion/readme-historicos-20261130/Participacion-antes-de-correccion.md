# Participación — etapa 4.1

## Actualización compatible — etapa 4.2

El 400 de validación puede añadir `campos: {"nombre":"Completa este campo."}` manteniendo
`codigo` y `mensaje`. El mapa se omite si está vacío; nunca contiene valores rechazados ni
trazas. Ampliación autorizada y comprobada con 21 casos MVC, sin modificar reglas ni migraciones.
El POST desde Android, los estados de envío y la comprobación GET/SQL se documentan en
[el informe 4.2](../../docs/validacion/postulacion-remota-20261129/Informe.md), con base exclusiva
de pruebas y limpieza de solo los dos UUID creados. Los resultados de 4.1 que siguen son históricos.

Nota de revisión para publicación: el ejecutor `localFlowTest` de 4.1 comprueba que cada error
tenga exactamente dos propiedades. Esa condición rechazaría un 400 válido con `campos`.
No se reejecutó ese recorrido con el formato ampliado: queda pendiente adaptar el verificador,
sin modificar el contrato compatible ni atribuirle un fallo observado en la integración Android.

CRUD de **postulaciones académicas ficticias**, almacenadas localmente en PostgreSQL.
No equivale a recepción o aceptación institucional de CIM UC. Sin autenticación, correos,
archivos, integración Android ni API externa. Escucha únicamente en **127.0.0.1:8082**.

## Requisitos y arquitectura

Mismas versiones ya usadas por Catálogo: **Java 21**, **Spring Boot 3.5.16**, **Kotlin 2.0.21**,
**Gradle Wrapper 8.9**, gestión de dependencias 1.1.7. No hace falta Maven/Gradle global.
Wrapper incluido con checksum de distribución; en Unix puede usarse `sh ./gradlew`.
Dependencias: Web/Validation/Data JPA, Jackson Kotlin/reflection, Flyway core/PostgreSQL,
driver PostgreSQL y starter-test/JUnit. Sin nuevas librerías HTTP: se usa RestClient de Spring.

Flujo: **controller → service transaccional → repository JPA → PostgreSQL → DTO**.
`client` consulta Catálogo solo antes de crear; Catálogo es dueño de proyectos/condiciones,
Participación de solicitudes. Relación por proyectoId, sin FK entre bases ni duplicar el catálogo.
No se reservan ni descuentan cupos: PENDIENTE no significa aceptada. Los aportes/SAF Android
permanecen separados y sin cambios.

## Infraestructura y credenciales

El Compose existente conserva su nombre para no cambiar recursos de Catálogo. Se añadió
**otro servicio `participacion-postgres`**, PostgreSQL 17 (ejecutado **17.12**), puerto
**127.0.0.1:55433**, healthcheck y volumen `appcimuc-catalogo-local_participacion-pgdata`.
No se reutiliza ni borra el volumen de Catálogo.

Variables adicionales en `backend/.env`, ignorado por Git; ejemplos sin secretos en `.env.example`:

| Variable Compose | Ejemplo / uso |
|---|---|
| PARTICIPACION_DB_NAME | appcimuc_participacion |
| PARTICIPACION_TEST_DB_NAME | appcimuc_participacion_test, exclusiva para pruebas destructivas |
| PARTICIPACION_DB_USER | participacion_local |
| PARTICIPACION_DB_PASSWORD | Contraseña local de aplicación, sin valor por defecto |
| PARTICIPACION_POSTGRES_PASSWORD | Otra contraseña local para el administrador del contenedor |
| PARTICIPACION_DB_PORT | 55433; cambiar si está ocupado sin detener procesos ajenos |

Desde raíz, con `.env` completado sin sobrescribir credenciales existentes:

```powershell
docker compose --env-file backend/.env -f backend/compose.yaml config --quiet
docker compose --env-file backend/.env -f backend/compose.yaml up -d --wait participacion-postgres
# Ejecutar explícitamente también si el volumen ya existe: initdb no vuelve a ejecutar scripts.
docker compose --env-file backend/.env -f backend/compose.yaml exec -T participacion-postgres sh /docker-entrypoint-initdb.d/20-participacion.sh
```

`init-participacion.sh` conecta como administrador a `postgres`, crea rol/bases si faltan
y asigna propietarios de bases/esquemas. No elimina datos ni cambia contraseñas de roles ya
existentes. Se ejecutó explícitamente sobre el volumen ya inicializado y fue idempotente.
El usuario de aplicación tiene **NOSUPERUSER, NOCREATEDB, NOCREATEROLE**. No usar el administrador
para arrancar Spring. Cambiar `.env` no cambia automáticamente la contraseña de un rol existente.
No usar `down -v`, prune, recreación destructiva ni borrar almacenamiento para probar reinicios.

## Configuración y arranque del servicio

| Variable Spring | Valor / límite |
|---|---|
| PARTICIPACION_DB_URL | Obligatoria: jdbc:postgresql://127.0.0.1:55433/appcimuc_participacion |
| PARTICIPACION_DB_USER / PARTICIPACION_DB_PASSWORD | Obligatorias, usuario propio |
| PARTICIPACION_TEST_DB_URL | Solo postgresTest: .../appcimuc_participacion_test |
| CATALOGO_BASE_URL | Por defecto http://127.0.0.1:8081 |
| CATALOGO_CONNECT_TIMEOUT_MS | 1000 por defecto; permitido 1–10000 |
| CATALOGO_READ_TIMEOUT_MS | 2000 por defecto; permitido 1–30000 |

`.env` no se carga automáticamente en Spring. En PowerShell desde este servicio:

```powershell
$c = ConvertFrom-StringData (Get-Content ../.env -Raw -Encoding UTF8)
$env:PARTICIPACION_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.PARTICIPACION_DB_PORT)/$($c.PARTICIPACION_DB_NAME)"
$env:PARTICIPACION_TEST_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.PARTICIPACION_DB_PORT)/$($c.PARTICIPACION_TEST_DB_NAME)"
$env:PARTICIPACION_DB_USER = $c.PARTICIPACION_DB_USER
$env:PARTICIPACION_DB_PASSWORD = $c.PARTICIPACION_DB_PASSWORD
# Opcional: establecer CATALOGO_BASE_URL y los dos tiempos para cambiar los defaults.
.\gradlew.bat bootRun --console=plain
```

Catálogo debe estar disponible en la URL configurada; se conserva su arranque/documentación actual.
Alternativa: `java -jar build/libs/participacion-service-0.0.1-SNAPSHOT.jar`, con el mismo entorno.
Flyway aplica `V1__crear_solicitud.sql` una sola vez; Hibernate **validate**, SQL init desactivado,
Flyway clean desactivado. Sin create/create-drop/update ni solicitudes precargadas.
Migraciones ya aplicadas no se reescriben: usar una nueva versión para cambios futuros.

## Modelo y contrato HTTP

Solicitud: UUID `id`, `proyectoId`, `nombre`, `correo`, `institucion`, `motivacion`,
`estado` PENDIENTE/CANCELADA, `creadaEn`, `actualizadaEn`, `version` Long (`@Version` JPA).
Fechas UTC con precisión de microsegundos, coherente con PostgreSQL. DTO independientes:
CrearSolicitudRequest, EditarSolicitudRequest, CambiarEstadoRequest y SolicitudDto.

Prefijo `/api/v1`. Crear JSON `C`: proyectoId y los cuatro datos del solicitante.
Editar JSON `E`: nombre/correo/institucion/motivacion completos más version esperada.

| Método / ruta | Entrada | Resultado y errores de negocio |
|---|---|---|
| POST /solicitudes | C | 201 DTO + Location; 400, 422, 503 |
| GET /solicitudes?proyectoId=&page=&size= | Filtro opcional; page=0, size=20 | 200 página; 400 |
| GET /solicitudes/{id} | UUID | 200 DTO; 400 UUID inválido, 404 ausente |
| PUT /solicitudes/{id} | E | 200 DTO con nueva versión; 400, 404, 409 |
| PATCH /solicitudes/{id}/estado | {"estado":"CANCELADA","version":1} | 200 DTO con nueva versión; 400, 404, 409 |
| DELETE /solicitudes/{id}?version=2 | Versión esperada | 204 sin cuerpo; 400, 404, 409 |

Página propia `{items,page,size,totalElements,totalPages}`, orden **creadaEn ASC, id ASC**
con desempate determinista. `page>=0`, `size=1..100`; filtro vacío/blanco o mayor de 80 inválido.
No promete un snapshot de páginas frente a inserciones/eliminaciones concurrentes.

Reglas: obligatorios sin blancos; nombre/institución hasta 120, correo válido hasta 254,
motivación hasta 2000 y proyectoId hasta 80. El servidor genera UUID/fechas/estado inicial/versión.
JSON desconocido, campos controlados por servidor, proyectoId en edición o versión ausente/nula
se rechazan con 400. Editar solo PENDIENTE; cancelar conserva fila y datos; DELETE físico solo
CANCELADA. Se comprueba versión recibida y el SQL JPA usa **bloqueo optimista real**, no solo
una comparación en memoria. Una carrera entre escrituras también puede producir 409.

Crear exige que Catálogo responda con ese ID, aceptación true y cupos conocidos positivos.
404 de Catálogo o condiciones no elegibles → 422; error de transporte, respuesta inválida,
timeout o error remoto → 503 y sin solicitud guardada. No se envía correo ni se cuenta como
aceptación. Error uniforme, sin cuerpo remoto, datos personales ni trazas internas:

```json
{"codigo":"CONFLICTO_SOLICITUD","mensaje":"La versión o el estado de la solicitud no permiten esta operación."}
```

Códigos adicionales: ENTRADA_INVALIDA (400), SOLICITUD_NO_ENCONTRADA (404),
PROYECTO_NO_ELEGIBLE (422), CATALOGO_NO_DISPONIBLE (503), ERROR_INTERNO (500).
Sin autenticación: usar solo entorno académico aislado con información ficticia, no publicar la API.

## Pruebas ejecutables por Gradle

```powershell
.\gradlew.bat build --console=plain
# Con variables cargadas y PostgreSQL exclusivo preparado:
.\gradlew.bat postgresTest --console=plain
# Catálogo real en 8081; 8082 libre. Windows/PowerShell, lee ../.env:
.\gradlew.bat localFlowTest --console=plain
```

- `test`/`build`: **46 casos**, servicio con repositorio/Catálogo dobles, MVC con servicio doble,
  cliente RestClient contra servidor HTTP ficticio (incluido timeout). No son PostgreSQL/Catálogo reales.
  Cubre creación, límites/blancos/correo, rechazo de campos controlados, elegibilidad/desconocidos,
  400/422/503, consulta, orden de página, edición, cancelación, delete y versiones.
- `postgresTest`: **4 casos**, conexión PostgreSQL real y tarea protegida para URL terminada
  en `/appcimuc_participacion_test`. Tres prueban Flyway, CRUD/paginación por MockMvc y carrera
  de dos EntityManager con @Version; **Catálogo es doble** en esos tres. El cuarto inserta una
  fixture propia, cierra/reabre el contexto de servicio y verifica la fila; no llama a Catálogo.
  Ese reinicio de contexto no equivale por sí solo a reiniciar una JVM o el contenedor.
  Limpieza solo de UUID creados por los tests, cancelando antes de eliminar; no deleteAll/truncate.
- `localFlowTest`: ejecutor PowerShell de HTTP real con **ambos microservicios**. No depende de
  test ni repite la suite. Primero arranca contra base principal para migrar/consultar sin insertar;
  luego todo el CRUD destructivo usa **la base exclusiva *_test**. Bloquea si 8082 está ocupado.
  Reinicia solo sus JVM y `participacion-postgres`; no detiene Catálogo ni su PostgreSQL.
  Usa un destino local cerrado para comprobar 503 sin interrumpir el servicio ajeno.
  Deja detenida su JVM al terminar y ambos contenedores conservados. En fallo guarda avance
  en build/flujo-real-parcial.json, sin borrar registros para ocultar el fallo.

Informes: `build/reports/tests/test/`, `build/reports/tests/postgresTest/`,
`build/flujo-real.json` y logs de arranque `build/flujo-*.out.log`, ignorados por Git.
En otros sistemas ejecutar manualmente el mismo recorrido HTTP, manteniendo base exclusiva y
el registro antes de reiniciar JVM/contenedor; no se probó el ejecutor PowerShell fuera de Windows.

## Resultados reales — 2026-11-29

- `build`: **BUILD SUCCESSFUL**, 8 s; 46 pruebas, cero fallos/errores/omitidas.
- `postgresTest`: **BUILD SUCCESSFUL**, 11 s; 4 pruebas, cero fallos/errores/omitidas.
- `localFlowTest`: **BUILD SUCCESSFUL**, 46 s; sin usar dobles para el recorrido de ambos servicios.
  [Registro del recorrido final](validacion/flujo-real-20261129.json).
- Solicitud ficticia final `a03d2d44-7fda-4e23-81aa-fb8d8278c85f`: POST 201/v0, detalle/página 200,
  PUT 200/v1; versión vieja y borrado pendiente 409. **Antes de eliminar**, todos sus campos
  permanecieron iguales tras JVM **22536→33664** y reinicio de PostgreSQL con mismo contenedor
  `4826fdba465ecd9c87cd1af333121198c78c025c16857c247eaa3e23e12e9a4b` y volumen persistente.
  Después PATCH 200/v2, GET aún 200 (historial), DELETE viejo 409, DELETE 204 y GET 404.
- POST inválido 400, proyecto cerrado/inexistente 422; destino de Catálogo cerrado 503 sin fila
  adicional. Cupos de proy-energia quedaron en 2. Catálogo real y contenedor anteriores intactos.
- Flyway V1 exitosa en **ambas bases**; control SQL final: cero solicitudes en principal y pruebas.
  Los dos PostgreSQL quedan healthy; Participación detenido, 8082 libre, Catálogo sigue en 8081.
- Hubo fallos iniciales **en fixtures Mockito** (matchers null en parámetros Kotlin y reconfiguración
  de un stub que lanzaba). Se corrigieron y ambas suites quedaron verdes. El primer localFlowTest
  completó el recorrido, pero el ejecutor agotó timeout dejando la JVM hija abierta; se corrigió
  el cierre de esa JVM propia y se repitió el recorrido con éxito. No se cambiaron migraciones aplicadas.
- JAR SHA-256: `423E2698A85A61CDD56D6CE8FB42155EFEE4495F268FBECF24EA263B90F047A3`.
- Diff y archivos nuevos revisados: sin eliminaciones inesperadas ni cambios en Android/Catálogo;
  comprobaciones de whitespace sin errores (avisos LF/CRLF locales). Credenciales contrastadas
  sin hallazgos en fuentes/evidencia publicables; `.env`, DevLog y builds continúan ignorados.
  No se realizaron commits ni push.
- No se midió cobertura: los conteos **no acreditan 80%**. No se probaron carga, fallos de disco,
  reinstalación, recuperación de backups ni integración Android. No hay bloqueo actual para este alcance.
  Autenticación, integración Android, archivos y API externa quedan fuera de esta etapa.
