# Catálogo — AppCIMUC (etapa 2.1)

**Actualización etapa 2.2 (2026-11-29):** PostgreSQL real, migraciones, HTTP y persistencia
tras reiniciar servicio/contenedor **verificados**. Configuración Compose, comandos y resultados
en [VERIFICACION_POSTGRESQL.md](VERIFICACION_POSTGRESQL.md). Los bloqueos y pendientes
indicados más abajo corresponden al registro histórico de la etapa 2.1.

Microservicio académico independiente, solo para ejecución local y datos ficticios.
No representa convocatorias, recepción de solicitudes ni actividad institucional de CIM UC.
No implementa Participación, autenticación, gateway, descubrimiento ni API externa.
No cambia ni integra todavía Android.

## Requisitos y versiones

- JDK **21**. Verificado aquí con Temurin **21.0.11**.
- **Spring Boot 3.5.16**, versión estable de la rama 3.5. La [documentación oficial](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
  indica Java 17–25 y Gradle 8.4+ dentro de la rama 8.x: Java 21 y **Gradle 8.9** son compatibles.
- Kotlin **2.0.21**, compilador y librerías alineados. Proyecto separado del build Android;
  no cambia sus versiones, SDK ni herramientas. Plugin de gestión de dependencias 1.1.7.
- Wrapper Gradle incluido (scripts Windows/Unix, JAR y propiedades). Generado con Gradle 8.9;
  checksum de distribución obtenido de [Gradle](https://services.gradle.org/distributions/gradle-8.9-bin.zip.sha256).
  No se necesita Maven ni Gradle global. En Unix: `sh ./gradlew` si el archivo no tiene permiso ejecutable.
- PostgreSQL, recomendado **17**, con base dedicada y almacenamiento persistente. No requiere Docker.
  PostgreSQL y Docker **no fueron instalados ni arrancados** por esta etapa.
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
| `CATALOGO_DB_URL` | `jdbc:postgresql://127.0.0.1:5432/appcimuc_catalogo` |
| `CATALOGO_DB_USER` | Usuario propietario de esa base, por ejemplo `catalogo_local` |
| `CATALOGO_DB_PASSWORD` | Contraseña local elegida por quien prepara PostgreSQL |

Preparación **manual pendiente**, con un administrador PostgreSQL, si no existen rol/base:

```sql
CREATE ROLE catalogo_local LOGIN;
-- En psql, establecer contraseña interactivamente, sin escribirla en este documento:
\password catalogo_local
CREATE DATABASE appcimuc_catalogo OWNER catalogo_local;
CREATE DATABASE appcimuc_catalogo_test OWNER catalogo_local;
```

Usar bases nuevas dedicadas, no una base institucional ni con datos previos. La cuenta necesita
DDL en su esquema para Flyway. No usar la cuenta administradora para ejecutar el servicio.
Si se utiliza un PostgreSQL ya existente en contenedor, su directorio de datos debe tener volumen
persistente; borrar ese almacenamiento pierde los datos y no equivale a reiniciar el servicio.

En PowerShell, desde `backend/catalogo-service/`:

```powershell
$env:CATALOGO_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/appcimuc_catalogo'
$env:CATALOGO_DB_USER = 'catalogo_local'
$env:CATALOGO_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña local PostgreSQL' -AsSecureString)).Password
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
No hay endpoints de escritura en esta etapa.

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

### PostgreSQL real: ejecución explícita pendiente

Usar **la base de pruebas dedicada**, vacía inicialmente, en una terminal con las tres variables:

```powershell
$env:CATALOGO_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/appcimuc_catalogo_test'
.\gradlew.bat postgresTest --rerun-tasks --console=plain
```

Esta tarea no forma parte de `build`. Sus 2 pruebas no usan dobles ni una base alternativa:
comprueban producto PostgreSQL, versiones Flyway 1/2, segunda ejecución sin migraciones nuevas,
tres filas exactas, JPA/HTTP de los tres proyectos y 404. Fallan sin infraestructura configurada.
No borran ni reinicializan datos. Informe: `build/reports/tests/postgresTest/index.html`.
No ejecutarlas en una base compartida o modificada: esperan los tres ejemplos iniciales.

### Control manual de reinicio (pendiente)

1. Arrancar contra `appcimuc_catalogo_test`, consultar los tres IDs y registrar historial Flyway.
2. Solo en esa base ficticia, con cliente SQL, ejecutar y confirmar:
   `UPDATE proyecto_referencia SET titulo = 'Eficiencia de procesos - prueba reinicio' WHERE id = 'proy-energia';`
3. Verificar que GET devuelve ese título; detener el servicio con Ctrl+C y arrancarlo otra vez
   con las mismas variables. GET debe conservar el título modificado, los cupos y las tres filas.
   Flyway debe mantener dos migraciones exitosas, sin nueva carga inicial.
4. Para comprobar también reinicio de PostgreSQL, reiniciarlo conservando su directorio de datos
   y repetir el arranque/consulta. No eliminar bases, volúmenes ni directorios.
5. Reponer el título sintético con SQL:
   `UPDATE proyecto_referencia SET titulo = 'Eficiencia de procesos' WHERE id = 'proy-energia';`

La modificación testigo distingue conservar datos de volver a insertar valores iniciales idénticos.
Registrar respuestas y comandos sin contraseñas. Esta comprobación no queda acreditada por los mocks.

## Resultado de esta etapa

- Compilación/JAR y **13 casos aprobados** mediante wrapper, con Java 21.0.11; sin cambios Android.
- PostgreSQL local no detectado en 5432; sin variables de conexión alternativas.
  Docker CLI existe, pero su motor no responde. No se instaló ni arrancó infraestructura.
- **Migraciones, pruebas PostgreSQL y conservación tras reinicios no ejecutadas**.
  Se preparó su configuración y procedimiento, no se declara persistencia probada.
- Siguiente paso: preparar PostgreSQL local, ejecutar `postgresTest` y el control de reinicio.
  Participación y Retrofit quedan para etapas posteriores.
