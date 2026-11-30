# Catálogo — AppCIMUC

Microservicio académico independiente, solo para ejecución local y datos ficticios.
No representa convocatorias, recepción de solicitudes ni actividad institucional de CIM UC.
Participación consulta este servicio para validar la elegibilidad de una postulación.
La app Android no lo consulta directamente: su catálogo visual sigue siendo local, definido
en Kotlin con datos sintéticos. Sin autenticación, gateway, descubrimiento ni API externa.
Equipo y responsabilidades: [README principal](../../README.md#integrantes).

## Requisitos y versiones

- JDK **21**. Verificado aquí con Temurin **21.0.11**.
- **Spring Boot 3.5.16**, versión estable de la rama 3.5. La [documentación oficial](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
  indica Java 17–25 y Gradle 8.4+ dentro de la rama 8.x: Java 21 y **Gradle 8.9** son compatibles.
- Kotlin **2.0.21**, compilador y librerías alineados. Proyecto separado del build Android;
  no cambia sus versiones, SDK ni herramientas. Plugin de gestión de dependencias 1.1.7.
- Wrapper Gradle incluido (scripts Windows/Unix, JAR y propiedades). Generado con Gradle 8.9;
  checksum de distribución obtenido de [Gradle](https://services.gradle.org/distributions/gradle-8.9-bin.zip.sha256).
  No se necesita Maven ni Gradle global. En Unix: `sh ./gradlew` si el archivo no tiene permiso ejecutable.
- PostgreSQL **17**, con base dedicada y almacenamiento persistente; puede usarse el Compose
  incluido o una instalación propia equivalente.
- Red para la primera descarga de dependencias por wrapper/Maven Central.

Dependencias: Web, Validation, Data JPA, driver PostgreSQL y pruebas de Spring Boot.
Flyway core y módulo PostgreSQL son necesarios para las migraciones versionadas.
Jackson Kotlin y kotlin-reflect permiten DTO y componentes Kotlin. Las versiones de estas
librerías las gestiona Spring Boot; no hay H2 ni Testcontainers.

## Conexión local y variables

El servicio escucha únicamente en **127.0.0.1:8081**. No está preparado para exposición pública.
No hay credenciales por defecto ni secretos guardados. Todas estas variables son obligatorias:

| Variable | Significado / ejemplo ficticio |
|---|---|
| `CATALOGO_DB_URL` | Con el Compose/plantilla: `jdbc:postgresql://127.0.0.1:55432/appcimuc_catalogo_test` |
| `CATALOGO_DB_USER` | Usuario propietario de esa base, por ejemplo `catalogo_local` |
| `CATALOGO_DB_PASSWORD` | Contraseña local elegida por quien prepara PostgreSQL |

Desde `backend/catalogo-service/`, preparar infraestructura **solo con datos ficticios**:

```powershell
if (!(Test-Path ../.env)) { Copy-Item ../.env.example ../.env }
# Completar todos los marcadores de contraseñas en ../.env antes de continuar.
docker compose --env-file ../.env -f ../compose.yaml config --quiet
docker compose --env-file ../.env -f ../compose.yaml up -d --wait postgres
```

La plantilla [`../.env.example`](../.env.example) define `POSTGRES_DB=appcimuc_catalogo_test`,
`CATALOGO_DB_PORT=55432` y usuario de aplicación `catalogo_local`.
El contenedor escucha en 5432 internamente, publicado solo en `127.0.0.1:55432`;
los volúmenes conservan los datos. En un volumen nuevo, `init-catalogo.sh` crea el rol y asigna
la base/esquema: **no es un script para reejecutar sobre un rol existente**.
Con PostgreSQL propio, preparar un rol/base dedicados y permisos DDL para Flyway.
No usar el administrador como usuario de Spring ni borrar volúmenes para resolver credenciales.

En PowerShell, desde `backend/catalogo-service/`:

```powershell
$c = ConvertFrom-StringData (Get-Content ../.env -Raw -Encoding UTF8)
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.CATALOGO_DB_PORT)/$($c.POSTGRES_DB)"
$env:CATALOGO_DB_USER = $c.CATALOGO_DB_USER
$env:CATALOGO_DB_PASSWORD = $c.CATALOGO_DB_PASSWORD
.\gradlew.bat bootRun --console=plain
```

Las variables pertenecen a esa terminal; configurar también en cada nueva terminal de arranque.
Un archivo `.env` no se carga automáticamente; está ignorado para evitar publicar secretos.
Sin variables, conexión o permisos correctos el arranque debe fallar, no recurrir a una base en memoria.

## Capas, datos y contrato

Flujo para defensa oral: **controller → service (transacción de lectura) → repository JPA → PostgreSQL → DTO**.
`model` contiene `ProyectoReferencia`; `dto` evita exponer entidades JPA.
Catálogo es propietario de proyectos y sus condiciones, no de solicitudes.

| ID conservado de Android | Título ficticio | aceptaPostulaciones | cuposDisponibles |
|---|---|---|---|
| `proy-reciclaje` | Materiales reciclados | false | 0 |
| `proy-energia` | Eficiencia de procesos | true | 2 |
| `proy-mezclas` | Diseño de mezclas | true | 1 |

Fuente: `app/src/main/java/com/example/appcimuc/repository/CatalogoEjemplo.kt`.
Los IDs son los del catálogo existente; los proyectos siguen siendo sintéticos.
Los dos campos de condiciones admiten `null` (desconocido). El DTO conserva esos `null`
y agrega `puedePostular`, calculado únicamente como aceptación explícita y cupos conocidos > 0.
Desconocido **no habilita**; no se convierte en una afirmación institucional ni consume cupos.
Base y Bean Validation impiden IDs/títulos vacíos o demasiado largos y cupos negativos.
No hay endpoints de escritura.

| Método y ruta | Respuesta |
|---|---|
| GET `/api/v1/proyectos/{id}` | 200 DTO para un ID existente |
| GET `/api/v1/proyectos/{id}` | 404 `ApiError` cuando no existe |

Ejemplo, en otra terminal:

```powershell
Invoke-RestMethod 'http://127.0.0.1:8081/api/v1/proyectos/proy-energia'
curl.exe -i 'http://127.0.0.1:8081/api/v1/proyectos/no-existe'
```

```json
{"id":"proy-energia","titulo":"Eficiencia de procesos","aceptaPostulaciones":true,"cuposDisponibles":2,"puedePostular":true}
```

Error de ausencia uniforme, sin ID reflejado, trazas ni detalles de base:

```json
{"codigo":"PROYECTO_NO_ENCONTRADO","mensaje":"No existe el proyecto solicitado."}
```

## Migraciones y conservación

- `V1__crear_proyecto_referencia.sql`: tabla, clave primaria y restricciones.
- `V2__cargar_catalogo_sintetico.sql`: inserta los tres ejemplos una sola vez.
- Flyway registra versiones/checksums en `flyway_schema_history`. No modificar migraciones
  ya aplicadas: cambios posteriores mediante una nueva versión.
- Hibernate usa **validate**, no `create`, `create-drop` ni `update`; inicialización SQL genérica desactivada.
  Flyway clean desactivado. No hay carga por código en cada arranque.

## Compilación y pruebas

Desde el directorio del servicio:

```powershell
.\gradlew.bat --version
.\gradlew.bat build --console=plain
```

`build` empaqueta el JAR
ejecutable en `build/libs/catalogo-service-0.0.1-SNAPSHOT.jar`.
También puede arrancarse con `java -jar build/libs/catalogo-service-0.0.1-SNAPSHOT.jar` y el mismo entorno.

### Sin PostgreSQL: dobles y lógica

`test` (incluido en `build`) ejecuta 13 casos: 8 combinaciones de condiciones/DTO,
2 casos de servicio con repositorio simulado y 3 casos HTTP MockMvc con servicio simulado.
Comprueba 200, 404 y JSON con condiciones desconocidas; **no comprueba migraciones,
persistencia, socket HTTP ni una conexión real**. Informe: `build/reports/tests/test/index.html`.

### PostgreSQL real: ejecución explícita separada

Usar **la base de pruebas dedicada**, vacía inicialmente, en una terminal con las tres variables:

```powershell
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.CATALOGO_DB_PORT)/appcimuc_catalogo_test"
.\gradlew.bat postgresTest --rerun-tasks --console=plain
```

Esta tarea no forma parte de `build`. Sus 2 pruebas no usan dobles ni una base alternativa:
comprueban producto PostgreSQL, versiones Flyway 1/2, segunda ejecución sin migraciones nuevas,
tres filas exactas, JPA/HTTP de los tres proyectos y 404. Fallan sin infraestructura configurada.
No borran ni reinicializan datos. Informe: `build/reports/tests/postgresTest/index.html`.
No ejecutarlas en una base compartida o modificada: esperan los tres ejemplos iniciales.

### Cobertura y evidencia vigente

```powershell
.\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification --console=plain
```

Resultado acreditado: **13 pruebas, 0 fallos/errores/omitidas**; JaCoCo 0.8.13:
**27/31 líneas = 87,10%**, 6/6 ramas = 100%. Pasa el umbral de **80% de líneas**.
Se excluye solo el arranque Spring `*Application*`; no es cobertura visual de Android.
`postgresTest` y CRUD manual no entran en este reporte.
Para forzar una ejecución nueva, añadir `--rerun-tasks`; `--offline` exige caché previa.

Reportes generados: `build/reports/jacoco/test/{html/index.html,jacocoTestReport.xml}`.
[Verificación vigente y copias XML](../../docs/validacion/cierre-release/Postretiro-verificacion.md).
[Persistencia y PostgreSQL: informe histórico](VERIFICACION_POSTGRESQL.md).

## Integración y límites

- Iniciar este servicio antes de crear postulaciones en Participación; no descuenta cupos.
- Android habla con Participación mediante `10.0.2.2:8082`; la conexión entre servicios usa
  `127.0.0.1:8081`. [Arranque del sistema](../../README.md#backends-locales).
- No hay API externa implementada; el requisito de API externa mediante Retrofit sigue
  pendiente. Estos servicios propios no lo sustituyen ni acreditan EP4 completo.
