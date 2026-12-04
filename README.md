# AppCIMUC

Aplicación Android para explorar proyectos, capacidades de investigación y desarrollo e integrantes del Centro UC de Innovación en Madera (CIM UC).

Permite buscar contenidos y consultar sus relaciones. Las postulaciones se registran en un backend académico local (Spring Boot + PostgreSQL) y pueden consultarse, editarse, cancelarse y eliminarse desde la app; el contacto y los aportes de información son simulados.

El proyecto corresponde a un MVP académico desarrollado para la asignatura **DSY1105 · Desarrollo de Aplicaciones Móviles**. Utiliza datos sintéticos y no realiza trámites ni envíos a sistemas institucionales.

> **Alcance actual:** consulta externa manual de contexto de material en Wikipedia mediante Retrofit,
> separada del catálogo sintético y del backend propio. No se declara cumplimiento completo de EP4.

## Objetivo

Facilitar el descubrimiento y consulta de información sobre proyectos y capacidades de innovación en madera mediante una experiencia móvil clara.

La aplicación permite identificar proyectos de interés, conocer sus capacidades y equipo asociado y expresar interés en colaborar mediante formularios: la postulación se registra en el backend local y el contacto y los aportes son simulados.

## Integrantes

| Integrante | Responsabilidad confirmada |
|---|---|
| Sebastián Valderrama | Desarrollo de la aplicación y backend. |
| Vicente Rodríguez | Diseño visual de la aplicación. |

Estas responsabilidades no atribuyen contribuciones más específicas ni cambian la autoría del historial Git.

## Qué es real y qué es simulado

Verificado contra el código actual (`viewmodel/ParticipacionViewModel.kt`, `ContactoViewModel.kt`, `repository/*`).

| Flujo | Estado | Detalle |
|---|---|---|
| Catálogo en la app (proyectos, capacidades, integrantes) | Local | Datos sintéticos en `CatalogoEjemplo.kt`; la app no consulta el servicio Catálogo. |
| Postulación | **Real (backend local)** | `POST /api/v1/solicitudes` al servicio Participación, que valida el proyecto contra Catálogo y persiste en PostgreSQL. Datos ficticios; no envía correos, no implica aceptación y no descuenta cupos. |
| Gestión de solicitudes | **Real (backend local)** | Listar, consultar, editar, cancelar y eliminar con control de versión. |
| Contacto | Simulado | Validación, resumen y confirmación solo en memoria; no envía ni persiste datos. |
| Aporte de información | Simulado | Validación y confirmación locales; no se envía ni se guarda. |
| Respaldo del aporte (SAF) | Local, no se sube | Solo se guarda URI y nombre en memoria; se lee un byte para comprobar acceso. |
| Preferencias de filtros | Local | Preferences DataStore. |

## Funcionalidades

### Inicio

- Presentación de la aplicación.
- Indicadores calculados desde el catálogo.
- Proyectos destacados.
- Acceso directo a la exploración de contenidos.

### Exploración

- Catálogo organizado en **Proyectos**, **Capacidades** e **Integrantes**.
- Búsqueda por texto.
- Filtros por categoría y año para proyectos.
- Contador de resultados.
- Limpieza de búsqueda y filtros.
- Mensajes cuando no existen coincidencias.

### Detalle de proyectos

- Título y descripción.
- Categoría, año y estado.
- Disponibilidad de cupos cuando se conoce.
- Capacidades e integrantes relacionados.
- Acceso a recursos de demostración disponibles.
- Acciones de contacto, postulación y aporte de información.

Las capacidades y los integrantes cuentan con fichas propias que permiten consultar sus proyectos relacionados.

### Contacto simulado

El formulario solicita:

- Nombre.
- Correo electrónico.
- Mensaje.

Los datos se validan antes de mostrar un resumen. El usuario puede regresar para editarlos y confirmar la solicitud simulada.

### Postulación a proyectos

Disponible para proyectos que aceptan postulaciones y tienen cupos.

El formulario solicita:

- Nombre completo.
- Correo electrónico.
- Institución o universidad.
- Motivación y competencias relevantes.

La postulación se registra en el backend académico local (servicio Participación). No modifica los cupos ni incorpora integrantes al proyecto. Si se interrumpe el envío, el servidor podría haberla guardado y reintentar podría duplicarla (no hay idempotencia).

### Gestión de solicitudes

Desde **Detalle del proyecto → Consultar y gestionar solicitudes**:

- Listado por proyecto, páginas de 20 y consulta por UUID.
- Edición de nombre, correo, institución y motivación solo en estado PENDIENTE.
- Cancelación con confirmación: conserva el registro como historial.
- Eliminación definitiva con confirmación, solo en estado CANCELADA.
- Control de versión optimista; ante un resultado incierto se exige volver a consultar.
  No hay reenvío automático ni garantía de idempotencia.

### Aporte de información

El formulario solicita:

- Nombre.
- Correo de contacto.
- Asunto o tipo de información.
- Contenido del aporte.
- Fuente o respaldo opcional.

La aplicación valida los campos y muestra una confirmación simulada. No realiza una evaluación institucional ni envía información al equipo del centro.

El respaldo opcional permite seleccionar un PDF o imagen mediante SAF, reemplazarlo o quitar
su selección. Solo mantiene URI/nombre en memoria y lee un byte para comprobar acceso;
**no copia ni sube el contenido**, ni garantiza acceso después de terminar el proceso.

## Flujo de uso

1. Abrir **Inicio**.
2. Seleccionar **Explorar proyectos** o la opción **Explorar** de la navegación inferior.
3. Elegir el tipo de contenido.
4. Buscar y aplicar los filtros disponibles.
5. Abrir una ficha para consultar su información.
6. Navegar hacia capacidades, integrantes o recursos relacionados.
7. Completar alguna de las acciones disponibles en el proyecto.
8. Regresar al catálogo para continuar la exploración.

## Catálogo de demostración

La muestra incluida contiene tres proyectos, dos categorías, dos integrantes y dos capacidades.

| Proyecto | Año | Estado | Cupos |
|---|---|---|---|
| Materiales reciclados | 2025 | Finalizado | Sin cupos |
| Eficiencia de procesos | 2026 | En desarrollo | 2 |
| Diseño de mezclas | 2026 | En desarrollo | 1 |

Los datos están definidos en:

`app/src/main/java/com/example/appcimuc/repository/CatalogoEjemplo.kt`

Las relaciones entre proyectos, capacidades e integrantes se representan mediante identificadores.

Los documentos de demostración se encuentran en:

`app/src/main/res/raw/`

## Arquitectura

### Sistema

```text
App Android (MVVM, Compose)
 └─ HTTP (debug/release en emulador: 10.0.2.2:8082) ─▶ Participación (Spring Boot, 127.0.0.1:8082) ─▶ PostgreSQL
                                                           └─ HTTP ─▶ Catálogo (Spring Boot, 127.0.0.1:8081) ─▶ PostgreSQL
```

| Componente | Ubicación | Puerto / destino |
|---|---|---|
| App Android | `app/` | Emulador; host de la PC visto como `10.0.2.2` |
| Catálogo | `backend/catalogo-service/` | `127.0.0.1:8081` |
| Participación | `backend/participacion-service/` | `127.0.0.1:8082`; consulta Catálogo en `CATALOGO_BASE_URL` (por defecto `http://127.0.0.1:8081`) |
| PostgreSQL 17 | `backend/compose.yaml` | Bases separadas por servicio; puertos locales por defecto 55432 / 55433 |

Ambos servicios escuchan solo en `127.0.0.1`; no están preparados para exposición pública.

### Aplicación Android

La aplicación utiliza una separación de responsabilidades basada en **MVVM**.

| Capa | Responsabilidad |
|---|---|
| `model` | Define catálogo, solicitudes, recursos y preferencias. |
| `repository` | Resuelve datos locales, DataStore, SAF y acceso HTTP al backend propio mediante Retrofit. |
| `viewmodel` | Gestiona el estado, las búsquedas, los filtros, las validaciones y los formularios. |
| `ui` | Representa el estado mediante Jetpack Compose y comunica acciones mediante callbacks. |

El flujo de interacción es:

**Acción del usuario → callback → ViewModel → lógica o repositorio → actualización del estado → interfaz**

### ViewModels principales

- **MainViewModel:** administra el catálogo, la exploración y las preferencias de filtros.
- **ContactoViewModel:** comparte el estado entre formulario, resumen y confirmación del contacto.
- **ParticipacionViewModel:** gestiona los formularios de postulación y aporte asociados a un proyecto.

El estado de pantalla se expone mediante `StateFlow`.

También existe `SolicitudesViewModel` para la gestión remota de solicitudes.

## Endpoints

### Propios

| Servicio | Método y ruta | Uso |
|---|---|---|
| Catálogo | `GET /api/v1/proyectos/{id}` | Referencia de proyecto; la usa Participación para validar elegibilidad |
| Participación | `POST /api/v1/solicitudes` | Crear postulación (201 + `Location`) |
| Participación | `GET /api/v1/solicitudes?proyectoId=&page=&size=` | Listar (por defecto `page=0`, `size=20`) |
| Participación | `GET /api/v1/solicitudes/{id}` | Consultar |
| Participación | `PUT /api/v1/solicitudes/{id}` | Editar (requiere `version`) |
| Participación | `PATCH /api/v1/solicitudes/{id}/estado` | Cancelar (`CANCELADA` + `version`) |
| Participación | `DELETE /api/v1/solicitudes/{id}?version=` | Eliminar (204) |

Participación devuelve errores `{codigo, mensaje}` y puede añadir `campos` en un 400 de
validación. Maneja 400, 404, 405, 409, 415, 422, 500 y 503 (Catálogo no disponible).

### Externo: contexto de material (2026-11-30)

Solo el detalle de `proy-reciclaje` incorpora, debajo de Descripción, **Contexto externo: tablero de
fibra de densidad media (MDF)**. “Consultar” realiza `GET https://es.wikipedia.org/api/rest_v1/page/summary/Tablero_de_fibra_de_densidad_media`
con User-Agent AppCIMUC identificable y sin datos personales. Reutiliza Retrofit/Gson existentes.
No hay llamadas al entrar, recomponer, rotar o recuperar conectividad ni reintentos automáticos.

La tarjeta distingue carga, resultado y error con reintento manual. Valida tipo de respuesta, idioma,
título, extracto y URL HTTPS exacta del artículo. Desactiva reintentos de transporte y redirecciones.
Respeta `Retry-After` en segundos o fecha HTTP; un 429 sin valor válido aplica 60 segundos.
El bloqueo de consultas y la espera se comparten en memoria durante el proceso.
El ViewModel conserva el resultado durante rotación, no después de morir el proceso.

Presenta texto plano original **en español**, sin traducción, recortes ni imágenes externas.
Atribución: [Wikipedia y sus colaboradores](https://es.wikipedia.org/wiki/Tablero_de_fibra_de_densidad_media),
[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), extracto sin modificaciones.
Es información externa general: **no confirma los materiales utilizados en este proyecto**
ni constituye información institucional de CIM UC. No se restaura Crossref ni bibliografía.

Ver [evidencia de implementación y validación actual](docs/validacion/wikipedia-material-20261130/Validacion.md).

## Estado y persistencia

La aplicación distingue entre estado temporal, restaurable y persistente.

| Información | Mecanismo | Comportamiento |
|---|---|---|
| Catálogo | Datos definidos en Kotlin | Se obtiene desde la muestra incluida en la aplicación. |
| Búsqueda, filtros y tipo de contenido | ViewModel y SavedStateHandle | Permite conservar valores durante el uso y restaurarlos cuando Android recupera la tarea. |
| Posición de los listados | Estado de interfaz restaurable | Mantiene el contexto de exploración según el ciclo de vida de la pantalla. |
| Preferencias de filtros | Preferences DataStore | Conserva la preferencia y los filtros habilitados entre aperturas. |
| Borradores de formularios | ViewModel en memoria | Se conservan durante rotación, pero pueden perderse si termina el proceso. |
| Solicitudes enviadas | PostgreSQL del servicio Participación | Persisten en el backend; no se almacenan en DataStore. |

### Recordar filtros de proyectos

La opción está desactivada por defecto.

Cuando se activa, la aplicación guarda:

- La preferencia de recordar filtros.
- La categoría seleccionada.
- El año seleccionado.

Al desactivarla se eliminan los filtros persistidos.

La búsqueda libre, los nombres, los correos y el contenido de los formularios no se guardan en DataStore.

La restauración de una tarea tiene prioridad sobre los filtros persistidos. En un inicio nuevo se aplican las preferencias guardadas cuando corresponde.

## Estructura del proyecto

```text
AppCIMUC/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/appcimuc/
│       │   ├── MainActivity.kt
│       │   ├── model/
│       │   ├── repository/
│       │   ├── viewmodel/
│       │   └── ui/
│       │       ├── navigation/
│       │       └── theme/
│       ├── assets/licenses/
│       └── res/
│           ├── drawable/
│           ├── font/
│           ├── raw/
│           └── values/
├── docs/
├── backend/
│   ├── .env.example
│   ├── compose.yaml
│   ├── postgres/
│   ├── catalogo-service/
│   └── participacion-service/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
├── gradlew.bat
└── README.md
```

## Tecnologías

| Componente | Versión o configuración |
|---|---|
| Lenguaje | Kotlin 2.0.21 |
| Interfaz | Jetpack Compose |
| Componentes visuales | Material 3 |
| Android Gradle Plugin | 8.7.3 |
| Gradle Wrapper | 8.9 |
| Objetivo Java / JVM Android | 17 |
| Compose BOM | 2024.12.01 |
| Navigation Compose | 2.8.5 |
| Lifecycle ViewModel Compose | 2.8.7 |
| Preferences DataStore | 1.1.1 |
| Retrofit / Gson | 2.11.0 |
| JaCoCo | 0.8.13 |
| Backends | Spring Boot 3.5.16, Kotlin 2.0.21, Java 21, Flyway, PostgreSQL 17 |
| Android mínimo | API 24 · Android 7.0 |
| compileSdk | 35 |
| targetSdk | 35 |

**Identificador de aplicación:** `com.example.appcimuc`

## Requisitos de ejecución

- Android Studio compatible con la configuración del proyecto.
- JDK 17 para Gradle Android o JDK 21 (usado en la verificación); los backends requieren JDK 21.
- Android SDK Platform 35.
- Emulador Android 7.0 o superior para el flujo completo; la conexión actual al backend usa `10.0.2.2`.
- Conexión a internet para descargar Gradle y dependencias durante la configuración inicial.

El catálogo, el contacto y los aportes funcionan sin servidor. Las postulaciones y su gestión requieren los backends locales activos.

Para los backends:

- JDK 21 (toolchain de Gradle; cada servicio trae su wrapper Gradle 8.9).
- Docker con Compose para PostgreSQL 17 (`backend/compose.yaml`), o un PostgreSQL propio con bases dedicadas.
- Archivo `backend/.env` creado desde `backend/.env.example` (ignorado por Git; sin contraseñas en el repositorio).

## Instalación y ejecución

### Desde Android Studio

1. Clonar el repositorio:

   ```bash
   git clone https://github.com/sevalderramar/AppCIMUC.git
   ```

2. Abrir la carpeta `AppCIMUC` en Android Studio.
3. Configurar el JDK de Gradle (17 o 21 para Android; 21 para los servicios independientes).
4. Sincronizar el proyecto.
5. Instalar los componentes del SDK solicitados.
6. Seleccionar un emulador para verificar también postulaciones y CRUD.
7. Ejecutar la configuración `app`.

### Backends locales

Detalle completo, variables y preparación de bases en
[`backend/catalogo-service/README.md`](backend/catalogo-service/README.md) y
[`backend/participacion-service/README.md`](backend/participacion-service/README.md). Resumen (PowerShell, desde la raíz):

```powershell
# Preparar solo si no existe; después completar TODOS los marcadores de contraseña locales.
if (!(Test-Path backend/.env)) { Copy-Item backend/.env.example backend/.env }
# No usar los marcadores de .example como contraseñas.
docker compose --env-file backend/.env -f backend/compose.yaml config --quiet
docker compose --env-file backend/.env -f backend/compose.yaml up -d --wait
```

En una terminal nueva **desde la raíz**, iniciar Catálogo:

```powershell
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.CATALOGO_DB_PORT)/$($c.POSTGRES_DB)"
$env:CATALOGO_DB_USER = $c.CATALOGO_DB_USER
$env:CATALOGO_DB_PASSWORD = $c.CATALOGO_DB_PASSWORD
.\backend\catalogo-service\gradlew.bat -p backend/catalogo-service bootRun --console=plain
```

En otra terminal **desde la raíz**, iniciar Participación:

```powershell
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:PARTICIPACION_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.PARTICIPACION_DB_PORT)/$($c.PARTICIPACION_DB_NAME)"
$env:PARTICIPACION_DB_USER = $c.PARTICIPACION_DB_USER
$env:PARTICIPACION_DB_PASSWORD = $c.PARTICIPACION_DB_PASSWORD
$env:CATALOGO_BASE_URL = $c.CATALOGO_BASE_URL
.\backend\participacion-service\gradlew.bat -p backend/participacion-service bootRun --console=plain
```

`.env` no se carga automáticamente en Spring. La plantilla usa Catálogo en
`appcimuc_catalogo_test` y Participación en `appcimuc_participacion`, con otra base
`appcimuc_participacion_test` exclusiva para pruebas. Puertos PostgreSQL por defecto
55432/55433. Para reproducir el CRUD ficticio aislado, sustituir en la URL de Participación
`PARTICIPACION_DB_NAME` por `PARTICIPACION_TEST_DB_NAME`.

No publicar `.env` ni imprimir contraseñas. Los scripts inicializan volúmenes nuevos; cambiar
`.env` no actualiza contraseñas de roles existentes. No borrar volúmenes para solucionar
credenciales. Comprobar puertos libres y detener solo procesos propios con Ctrl+C.

### Android debug

```powershell
.\gradlew.bat :app:assembleDebug
# URL por defecto http://10.0.2.2:8082/; solo se acepta 10.0.2.2 o 127.0.0.1:
.\gradlew.bat :app:assembleDebug -PparticipacionBaseUrl=http://10.0.2.2:8082/
```

Debug permite texto plano solo hacia `10.0.2.2` y `127.0.0.1` (`app/src/debug/res/xml/red_local_debug.xml`).

### Android release (evaluación en emulador)

```powershell
.\gradlew.bat :app:assembleRelease -PparticipacionReleaseUrl=http://10.0.2.2:8082/
# Salida: app/build/outputs/apk/release/app-release.apk
```

- `participacionReleaseUrl`: solo `http(s)://10.0.2.2`, sin credenciales ni query y terminada en `/`. Sin valor por
  defecto: si se omite, las solicitudes fallan de forma controlada sin red.
- Release permite texto plano solo hacia `10.0.2.2` (`app/src/release/res/xml/red_release_emulador.xml`).
- Requiere la firma configurada (ver [Firma release](#firma-release-sin-secretos)).
- Release y debug comparten `applicationId`, pero tienen firmas distintas y no pueden
  actualizarse entre sí. Usar un emulador aislado para release; no desinstalar ni borrar datos
  sin autorización. Las actualizaciones con la misma firma admiten `adb install -r`.

### Dispositivo físico

Activar las opciones de desarrollador y la depuración correspondiente.

Puede utilizarse:

- Conexión USB, autorizando el computador desde el teléfono.
- Depuración inalámbrica, si el dispositivo la admite.

La versión actual no está verificada en dispositivo físico. Las postulaciones no funcionarían sin cambios: las URL
aceptadas apuntan al host del emulador.

## Compilación

Desde PowerShell, en la raíz del proyecto:

```powershell
.\gradlew.bat :app:assembleDebug
```

En Linux o macOS:

```bash
bash gradlew :app:assembleDebug
```

## Análisis estático

Desde PowerShell:

```powershell
.\gradlew.bat :app:lintDebug
```

En Linux o macOS:

```bash
bash gradlew :app:lintDebug
```

El informe se genera en:

`app/build/reports/lint-results-debug.html`

## Pruebas

Evidencia vigente: [pruebas, cobertura, firma y CRUD de la release](docs/validacion/cierre-release/Postretiro-verificacion.md).
Incluye creación, listado, consulta, edición, cancelación y eliminación mediante UI, contraste
GET/SQL, limpieza exclusiva de la solicitud ficticia y cupos intactos. Las pruebas JVM,
compilación y análisis estático no sustituyen la verificación de interacción.

### Pruebas automatizadas y cobertura

JaCoCo 0.8.13 con umbral de **80% de líneas** en los tres módulos. Comandos (PowerShell):

```powershell
.\gradlew.bat :app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification
.\backend\catalogo-service\gradlew.bat -p backend/catalogo-service test jacocoTestReport jacocoTestCoverageVerification
.\backend\participacion-service\gradlew.bat -p backend/participacion-service test jacocoTestReport jacocoTestCoverageVerification
```

`postgresTest` y `localFlowTest` son tareas separadas (requieren PostgreSQL) y no entran en la cobertura.
Informes: `app/build/reports/jacoco/jacocoDebugUnitTestReport/` y `backend/*/build/reports/jacoco/test/`.

**Resultados acreditados de las fuentes actuales (2026-11-30):** suites completas
ejecutadas con `--rerun-tasks`, sin filtros; 138 pruebas, 0 fallos/errores/omitidas.

| Módulo | Suites / pruebas | Líneas | Ramas | Umbral 80% LINE |
|---|---|---|---|---|
| Android (alcance lógico JVM debug) | 10 / 69 | 802/857 = **93,58%** | 577/753 = 76,63% | Pasó |
| Catálogo | 3 / 13 | 27/31 = **87,10%** | 6/6 = 100% | Pasó |
| Participación | 4 / 56 | 133/135 = **98,52%** | 56/74 = 75,68% | Pasó |
| **Total, suma de contadores** | **17 / 138** | **962/1023 = 94,04%** | **639/833 = 76,71%** | **3/3 pasan** |

Sin umbral de ramas; CRUD manual release no incluido en la medición JVM.
[Comandos, XML, logs y límites actuales](docs/validacion/cierre-release/Postretiro-verificacion.md).

Se supera el 80% de **líneas del alcance lógico documentado**, con exclusiones justificadas;
no es cobertura visual ni una afirmación del 80% de ramas. El historial de métricas se conserva
en [ESTADO.md](docs/validacion/cobertura/ESTADO.md). Para forzar una nueva ejecución futura,
añadir `--rerun-tasks`; `--offline` requiere dependencias previamente descargadas.

**Incluye:** ViewModels, UiState y validaciones, filtros y restauración, preferencias, repositorios, cliente HTTP,
modelos y DTO (Android); servicios, controladores, manejadores de error, cliente HTTP, modelos y DTO (backends).

**Excluye:** código generado (`R`, `BuildConfig`, `ComposableSingletons`), `MainActivity`, tema, pantallas Compose
declarativas (su lógica no visual se movió a `viewmodel`/`repository`) y clases `*Application` de Spring.
`ui/navigation/Routes` sigue medido. Son pruebas JVM: no hay pruebas instrumentadas (`androidTest`).

## Diseño

La interfaz utiliza la siguiente paleta:

| Uso | Color |
|---|---|
| Principal | `#1A3C5E` |
| Acento | `#B5621A` |
| Fondo | `#F4F1EC` |
| Tarjetas | `#FFFFFF` |
| Texto principal | `#1A1A1A` |
| Texto secundario | `#7A7267` |
| Bordes | `#DDD8CE` |

Las tipografías incluidas son:

- **Plus Jakarta Sans:** títulos y elementos destacados.
- **Inter:** texto y campos.

Sus licencias se encuentran en:

`app/src/main/assets/licenses/`

## Firma release sin secretos

- Credenciales en `keystore.properties` (raíz, ignorado por Git) a partir de
  [`keystore.properties.example`](keystore.properties.example), o variables `APPCIMUC_STORE_FILE`,
  `APPCIMUC_STORE_PASSWORD`, `APPCIMUC_KEY_ALIAS` y `APPCIMUC_KEY_PASSWORD`.
- En Windows, `storeFile` debe usar `/` (en `.properties`, `\` es carácter de escape).
- `.gitignore` cubre `*.jks`, `*.keystore` y `keystore.properties`. El keystore se guarda fuera del repositorio.
- Si faltan datos, `verificarFirmaRelease` detiene solo el release con un mensaje que no muestra valores; debug no se ve afectado.
- Verificar con `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`.
- **Límite:** la APK release solo funciona con los backends activos en la PC y en un emulador (`10.0.2.2`).

La release anterior al contexto Wikipedia tiene firma v2 válida (un firmante) y SHA-256:

```text
f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e
```

Es una salida local generada, no un archivo versionado. Comprobar una APK nueva con:

```powershell
Get-FileHash app/build/outputs/apk/release/app-release.apk -Algorithm SHA256
# Usar apksigner.bat de una versión instalada del Android SDK Build Tools:
& "$env:LOCALAPPDATA/Android/Sdk/build-tools/36.0.0/apksigner.bat" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

La ruta de SDK/Build Tools debe ajustarse a la instalación local. Huella del certificado,
identidad de la APK anterior y resultados en el [informe postretiro](docs/validacion/cierre-release/Postretiro-verificacion.md).
La nueva release Wikipedia tiene SHA-256
`8de6f00ad9a3090670da575a806aee7bbc0c1a02aadfe52cce0bcd44dc27d6ce`;
firma v2 e identidad instalada verificadas. La anterior se conservó fuera del repositorio.
Consulta rutas, pruebas actuales y límites en la [validación Wikipedia](docs/validacion/wikipedia-material-20261130/Validacion.md).

## Alcance y limitaciones

- El catálogo utiliza información sintética para demostración.
- La aplicación no reemplaza los canales institucionales del CIM UC.
- No incluye autenticación ni registro de cuentas.
- No envía correos ni solicitudes a sistemas institucionales.
- No ejecuta evaluaciones administrativas.
- Las postulaciones se guardan en PostgreSQL local con datos ficticios; los contactos y aportes no se almacenan.
- No utiliza servicios productivos; las bases y los servicios son locales y académicos.
- Las fotografías de proyectos son opcionales; la muestra asigna dos JPG ilustrativos a Materiales reciclados y Eficiencia de procesos. Ambos recursos están incluidos en el repositorio y no documentan proyectos reales de CIM UC.
- La cobertura completa de interacción y adaptación visual no está acreditada; ver límites en el informe vigente.

### Límites conocidos

- **Consulta externa Wikipedia implementada y comprobada en release. El backend propio no
  sustituye la API externa. No se declara cumplimiento completo de EP4.**
- SAF: no se verificó en dispositivo el fallo de lectura (cubierto por pruebas JVM).
- No se probó en tiempo de ejecución que release bloquee el texto plano hacia otros hosts; solo se revisó la configuración compilada.
- Sin minify/R8 y con `allowBackup="true"`.
- Postulaciones sin idempotencia: reintentar tras una interrupción podría duplicar la solicitud.
- La APK release depende de backends activos en la PC vía `10.0.2.2`; no está verificada en teléfono físico.

## Evidencias y antecedentes

- [Verificación actual: Wikipedia, pruebas Android, cobertura y firma release](docs/validacion/wikipedia-material-20261130/Validacion.md).
- [Verificación previa: pruebas, cobertura, firma y CRUD release postretiro](docs/validacion/cierre-release/Postretiro-verificacion.md).
- [Historial de mediciones y alcance de cobertura](docs/validacion/cobertura/ESTADO.md).
- [Casos y resultados históricos del MVP](docs/PRUEBAS_MVP.md).
- [Documentación anterior de los README, conservada para trazabilidad](docs/validacion/readme-historicos-20261130/Indice.md).

Los informes históricos conservan sus fechas, APK y límites; no representan nuevas ejecuciones
ni describen funciones retiradas como parte de la versión actual.
