# Etapa 2.2 — PostgreSQL real (2026-11-29)

## Infraestructura exclusiva y alcance

`docker info --format '{{.ServerVersion}}'` respondió **29.5.3**. Se comprobó que no había
Compose de este proyecto ni contenedores existentes y que 55432/8081 estaban libres.
Los cuatro volúmenes preexistentes de otro proyecto permanecieron sin cambios de nombre
ni operaciones de borrado/parada. No se reinstaló ni reconfiguró Docker.

- Compose: `backend/compose.yaml`, proyecto `appcimuc-catalogo-local`.
- Imagen oficial `postgres:17`, versión ejecutada **PostgreSQL 17.12** (Debian).
- Digest utilizado: `postgres@sha256:97fb53376be3e4fb1a8a61421daa69dcc3bf2fa39bda3259f5245f9a455af1a9`.
  La etiqueta mayor puede resolver otra revisión en futuras descargas; el digest identifica esta prueba.
- Contenedor creado: `appcimuc-catalogo-local-postgres-1`.
- Volumen persistente: `appcimuc-catalogo-local_catalogo-pgdata`, montado en `/var/lib/postgresql/data`.
- Puerto publicado **solo `127.0.0.1:55432` → 5432**; healthcheck `pg_isready` saludable.
- Base exclusiva `appcimuc_catalogo_test`; usuario de aplicación `catalogo_local` propietario de
  base/esquema, **sin SUPERUSER, CREATEDB ni CREATEROLE**. La cuenta administradora se usa solo
  para inicializar/verificar infraestructura, no para la conexión de Catálogo.
- `backend/.env` contiene contraseñas aleatorias locales distintas, no impresas en informes;
  `git check-ignore backend/.env` confirmó que Git lo ignora. El ejemplo no contiene secretos reales.
- El script `postgres/init-catalogo.sh` crea rol y permisos solo al inicializar un volumen vacío.
  `.gitattributes` mantiene LF para ejecutarlo en Linux aunque el host sea Windows.

No se creó Participación ni se integró Retrofit; Android y el código/migraciones del servicio
permanecieron sin cambios. Toda la información de dominio utilizada fue ficticia.

## Comandos de preparación y ejecución

Desde la raíz del repositorio (comandos ejecutados):

```powershell
docker info --format '{{.ServerVersion}}'
docker ps -a --format '{{.Names}}\t{{.Image}}\t{{.Ports}}'
docker volume ls --format '{{.Name}}'
git check-ignore backend/.env
docker compose --env-file backend/.env -f backend/compose.yaml config --quiet
docker compose --env-file backend/.env -f backend/compose.yaml up -d --wait
```

Para una preparación nueva, copiar **manualmente** `backend/.env.example` a `backend/.env`
solo si este último no existe y sustituir los dos marcadores con contraseñas locales distintas.
En esta sesión se generaron dos valores aleatorios de 32 bytes sin sobrescribir archivos existentes.
No ejecutar `config` sin `--quiet` ni publicar `.env`: se podrían mostrar credenciales.
Si 55432 ya está ocupado en otra máquina, cambiar `CATALOGO_DB_PORT` por un puerto libre;
no detener servicios ajenos. No usar este Compose con una base de otro proyecto.

Desde `backend/catalogo-service/`, cargar únicamente la conexión de aplicación:

```powershell
$config = ConvertFrom-StringData (Get-Content ../.env -Raw)
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($config.CATALOGO_DB_PORT)/$($config.POSTGRES_DB)"
$env:CATALOGO_DB_USER = $config.CATALOGO_DB_USER
$env:CATALOGO_DB_PASSWORD = $config.CATALOGO_DB_PASSWORD
java -jar build/libs/catalogo-service-0.0.1-SNAPSHOT.jar
```

Se reutilizó el JAR de la etapa anterior; para controlar el reinicio se lanzó con `Start-Process`,
guardando PID y stdout/stderr en `build/` (ignorado). Primer PID **34288**. El arranque
13:44:45–13:44:47 (-03:00) aplicó exactamente V1/V2 y sirvió HTTP en `127.0.0.1:8081`.

Las variables de `.env` no actualizan por sí solas roles/contraseñas de un volumen inicializado.
No borrar ese volumen para cambiar credenciales: mantenerlas coherentes o modificarlas
explícitamente con SQL en otra tarea autorizada.

## Pruebas ejecutadas con PostgreSQL real

Desde el directorio del servicio y con el entorno anterior:

```powershell
.\gradlew.bat postgresTest --rerun-tasks --console=plain
```

**BUILD SUCCESSFUL, 10 s, 5 tareas ejecutadas. Dos pruebas, cero fallos, errores u omitidos.**
La tarea `test` con los 13 casos anteriores de dobles **no se ejecutó**. La tarea real sí
recompiló sus clases por `--rerun-tasks`, según la configuración del servicio.

- Se verificó el producto JDBC **PostgreSQL**, sin H2 ni repositorios/servicios simulados.
- Flyway V1 y V2 aplicadas; una segunda llamada a migrar no ejecutó nuevas migraciones.
- Tres filas esperadas; lectura JPA de los tres proyectos y 404 mediante MockMvc real con contexto
  y base reales. MockMvc no abre un socket HTTP; por eso se comprobó también la aplicación arrancada.
- Informe XML: `build/test-results/postgresTest/TEST-com.example.appcimuc.catalogo.ProyectoPostgresTest.xml`.
- Informe HTML: `build/reports/tests/postgresTest/index.html`.

Consulta SQL ejecutada dentro del contenedor (desde raíz):

```powershell
docker compose --env-file backend/.env -f backend/compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U catalogo_local -d appcimuc_catalogo_test -c "SELECT tablename FROM pg_tables WHERE schemaname='public'; SELECT version,description,success FROM flyway_schema_history ORDER BY installed_rank; SELECT id,titulo,acepta_postulaciones,cupos_disponibles FROM proyecto_referencia ORDER BY id;"
```

Resultados: tablas `flyway_schema_history` y `proyecto_referencia`; versiones **1/2**, ambas
`success=true`; exactamente:

| ID | Título original | Acepta | Cupos |
|---|---|---|---|
| proy-energia | Eficiencia de procesos | true | 2 |
| proy-mezclas | Diseño de mezclas | true | 1 |
| proy-reciclaje | Materiales reciclados | false | 0 |

### HTTP real, sin dobles

```powershell
curl.exe -i 'http://127.0.0.1:8081/api/v1/proyectos/proy-energia'
curl.exe -i 'http://127.0.0.1:8081/api/v1/proyectos/no-existe'
```

El primero se ejecutó con `Invoke-WebRequest` y comprobaciones de cada campo:
**200**, `{"id":"proy-energia","titulo":"Eficiencia de procesos","aceptaPostulaciones":true,"cuposDisponibles":2,"puedePostular":true}`.
El segundo se comprobó con `curl.exe --output build/http-404.json --write-out '%{http_code}'`:
**404**, `{"codigo":"PROYECTO_NO_ENCONTRADO","mensaje":"No existe el proyecto solicitado."}`.

Un primer helper PowerShell recibió el 404 pero no recuperó su cuerpo desde `ErrorDetails`;
se corrigió la lectura usando curl, sin modificar producción. Asimismo se repitió solo la
lectura de metadatos Docker tras un problema de comillas de plantilla; no se repitió el reinicio.
No fueron defectos de configuración, migración ni servicio.

## Persistencia comprobada y restauración

El cambio testigo se realizó **con SQL**, no agregando endpoints de escritura:

```sql
UPDATE proyecto_referencia
SET titulo='Eficiencia de procesos - prueba persistencia 2.2'
WHERE id='proy-energia' AND titulo='Eficiencia de procesos'
RETURNING id,titulo;
```

Ejecutado con `psql -v ON_ERROR_STOP=1 -U catalogo_local -d appcimuc_catalogo_test -c "..."`
mediante `docker compose ... exec -T postgres`. Resultado **UPDATE 1**, confirmado por GET.

| Paso ejecutado | Evidencia real |
|---|---|
| Reinicio de Catálogo | Se verificó PID/comando de la JVM propia antes de detenerla con `Stop-Process`. PID **34288 → 33732**. GET conservó título testigo y cupos 2. |
| Flyway al arrancar de nuevo | Log 13:45:52 (-03:00): dos migraciones validadas, versión actual 2, `No migration necessary`. No se repuso la carga inicial. |
| Reinicio de PostgreSQL | `docker compose --env-file backend/.env -f backend/compose.yaml restart postgres`; se esperó healthcheck saludable. Catálogo continuó ejecutándose y GET recuperó el título testigo. |
| Identidad y almacenamiento | Mismo contenedor ID `63b36bd5920d39724524b92ae75febeedcac34b85531886c5598d6a4a8988e49`; nuevo `StartedAt=2026-11-29T16:46:11.897954097Z`. Montaje persistente `appcimuc-catalogo-local_catalogo-pgdata` intacto. |
| Restauración | SQL siguiente devolvió UPDATE 1; GET confirmó título original, aceptación true, cupos 2 y puedePostular true. |
| Control final | Tres filas originales y dos migraciones exitosas; contenedor saludable, sin borrados. |

```sql
UPDATE proyecto_referencia
SET titulo='Eficiencia de procesos'
WHERE id='proy-energia' AND titulo='Eficiencia de procesos - prueba persistencia 2.2'
RETURNING id,titulo;
```

Se preservó un **dato modificado**, no solo una carga inicial idéntica: esto permite distinguir
persistencia de una recreación silenciosa. No se reescribieron migraciones aplicadas.

## Estado al terminar y límites

- PostgreSQL queda **saludable y en ejecución**, con su volumen persistente. Catálogo queda
  disponible en **127.0.0.1:8081**, JVM propia PID 33732 al cierre de la verificación.
  Para detener esa JVM, verificar antes PID/comando o usar Ctrl+C si se arranca en primer plano;
  no detener procesos ajenos. No eliminar bases, contenedores ni volúmenes.
- Para reutilizar la infraestructura: el mismo `up -d --wait`; no hace falta recrear datos.
- Persistencia probada tras reinicio de JVM y del contenedor, no tras reinstalar Docker,
  eliminar volúmenes, recuperación de backups o fallo del disco/host. Sin prueba de acceso Android.
- Sin nuevas dependencias, cambios de migración, modificaciones de Android ni pruebas con dobles.
  No hubo `down -v`, prune, borrado de contenedores/volúmenes ni commits/push.
- Siguiente paso: acordar otra etapa para Participación; no implementada aquí.
