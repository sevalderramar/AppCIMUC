# AppCIMUC

Aplicación Android para explorar proyectos, capacidades de investigación y desarrollo e integrantes del Centro UC de Innovación en Madera (CIM UC).

Permite buscar contenidos y consultar sus relaciones. Las postulaciones se registran en un backend académico local (Spring Boot + PostgreSQL) y pueden consultarse, editarse, cancelarse y eliminarse desde la app; el contacto y los aportes de información son simulados.

El proyecto corresponde a un MVP académico desarrollado para la asignatura **DSY1105 · Desarrollo de Aplicaciones Móviles**. Utiliza datos sintéticos y no realiza trámites ni envíos a sistemas institucionales.

> **Actualización 4.3 (2026-11-29):** postulación debug usa el backend académico local
> y ahora permite consultar, editar, cancelar y eliminar solicitudes. Los apartados históricos
> que describen postulación solo simulada/sin servidor corresponden al MVP anterior;
> contacto y aportes sí siguen simulados. Ver [alcance y evidencia 4.3](docs/validacion/crud-android-20261129/Informe.md).

## Objetivo

Facilitar el descubrimiento y consulta de información sobre proyectos y capacidades de innovación en madera mediante una experiencia móvil clara.

La aplicación permite identificar proyectos de interés, conocer sus capacidades y equipo asociado y expresar interés en colaborar mediante formularios: la postulación se registra en el backend local y el contacto y los aportes son simulados.

## Integrantes

| Integrante | Rol | Aportes |
|---|---|---|
| Sebastian Valderrama | [PENDIENTE] | [PENDIENTE] |
| Vicente Rodriguez | [PENDIENTE] | [PENDIENTE] |

Roles y aportes por persona pendientes de confirmar por el equipo.

## Qué es real y qué es simulado

Verificado contra el código actual (`viewmodel/ParticipacionViewModel.kt`, `ContactoViewModel.kt`, `repository/*`).

| Flujo | Estado | Detalle |
|---|---|---|
| Catálogo en la app (proyectos, capacidades, integrantes) | Local | Datos sintéticos en `CatalogoEjemplo.kt`; la app no consulta el servicio Catálogo. |
| Postulación | **Real (backend local)** | `POST /api/v1/solicitudes` al servicio Participación, que valida el proyecto contra Catálogo y persiste en PostgreSQL. Datos ficticios; no envía correos, no implica aceptación y no descuenta cupos. |
| Gestión de solicitudes | **Real (backend local)** | Listar, consultar, editar, cancelar y eliminar con control de versión. |
| Contacto | Simulado | Validación, resumen y confirmación solo en memoria; no envía ni persiste datos. |
| Aporte de información | Simulado | Validación y confirmación locales; no se envía al backend. |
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

### Aporte de información

El formulario solicita:

- Nombre.
- Correo de contacto.
- Asunto o tipo de información.
- Contenido del aporte.
- Fuente o respaldo opcional.

La aplicación valida los campos y muestra una confirmación simulada. No realiza una evaluación institucional ni envía información al equipo del centro.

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
| `model` | Define las entidades del catálogo, recursos y preferencias. |
| `repository` | Proporciona datos, resuelve relaciones y administra el acceso a DataStore. |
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

Errores uniformes `{codigo, mensaje}`: 400, 404, 405, 409, 415, 422, 500 y 503 (Catálogo no disponible).

## Estado y persistencia

La aplicación distingue entre estado temporal, restaurable y persistente.

| Información | Mecanismo | Comportamiento |
|---|---|---|
| Catálogo | Datos definidos en Kotlin | Se obtiene desde la muestra incluida en la aplicación. |
| Búsqueda, filtros y tipo de contenido | ViewModel y SavedStateHandle | Permite conservar valores durante el uso y restaurarlos cuando Android recupera la tarea. |
| Posición de los listados | Estado de interfaz restaurable | Mantiene el contexto de exploración según el ciclo de vida de la pantalla. |
| Preferencias de filtros | Preferences DataStore | Conserva la preferencia y los filtros habilitados entre aperturas. |
| Borradores de formularios | ViewModel en memoria | Se conservan durante rotación, pero pueden perderse si termina el proceso. |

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
| Java / JVM | 17 |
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
- JDK 17.
- Android SDK Platform 35.
- Dispositivo o emulador con Android 7.0 o superior.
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
3. Configurar el JDK de Gradle en Java 17.
4. Sincronizar el proyecto.
5. Instalar los componentes del SDK solicitados.
6. Seleccionar un emulador o dispositivo físico.
7. Ejecutar la configuración `app`.

### Backends locales

Detalle completo, variables y preparación de bases en
[`backend/catalogo-service/README.md`](backend/catalogo-service/README.md) y
[`backend/participacion-service/README.md`](backend/participacion-service/README.md). Resumen (PowerShell, desde la raíz):

```powershell
# 1. PostgreSQL (lee backend/.env)
docker compose --env-file backend/.env -f backend/compose.yaml up -d --wait

# 2. Catálogo (127.0.0.1:8081): definir CATALOGO_DB_URL, CATALOGO_DB_USER y CATALOGO_DB_PASSWORD en la sesión
cd backend/catalogo-service; .\gradlew.bat bootRun --console=plain

# 3. Participación (127.0.0.1:8082), en otra terminal: definir PARTICIPACION_DB_URL, PARTICIPACION_DB_USER
#    y PARTICIPACION_DB_PASSWORD; CATALOGO_BASE_URL es opcional
cd backend/participacion-service; .\gradlew.bat bootRun --console=plain
```

Las contraseñas se ingresan en la sesión (ver README de cada servicio); no se escriben en archivos versionados.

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
- Release y debug comparten `applicationId` con firmas distintas: para instalar uno sobre el otro hay que desinstalar
  la app, lo que borra sus datos locales.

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

Etapa 4.2: [postulación Android con Retrofit al backend local — recorrido real, GET/SQL, reintento y limpieza](docs/validacion/postulacion-remota-20261129/Informe.md). Solo debug y datos ficticios; contacto/aporte siguen simulados y no hay garantía de idempotencia.

Cierre técnico EP3: [posición corregida, transición existente y pendientes táctiles/SAF](docs/validacion/ep3-cierre/Informe.md). Incluye evidencia nueva y límites; no declara EP3 al 100% ni cobertura del 80%. *(Histórico. Cobertura medida y umbral 80% de líneas cumplido en 4.5, 2026-11-29: ver [Pruebas automatizadas y cobertura](#pruebas-automatizadas-y-cobertura).)*

Etapa 3: [respaldo local opcional en aportes — API, verificaciones y límites](docs/validacion/respaldo/README.md). Selección mediante SAF, sin subida ni permisos generales de almacenamiento.

Diagnóstico acotado del buscador (2026-11-29): [resultado y control manual breve](docs/validacion/mvp11-emulador-20261129/DiagnosticoBuscador.md). Causa no aislada; sin cambios de producción y sin dispositivo conectado para reproducir en esta sesión.

Los casos y evidencias disponibles se encuentran en:

[Pruebas del MVP](docs/PRUEBAS_MVP.md)

Las verificaciones contemplan:

- Búsqueda y combinación de filtros.
- Resultados vacíos y limpieza.
- Consulta de fichas y relaciones.
- Visualización de recursos.
- Validaciones de formularios.
- Edición desde el resumen de contacto.
- Confirmaciones simuladas.
- Prevención de envíos duplicados.
- Adaptación de ventanas al teclado.
- Rotación y conservación del estado.
- Preferencias guardadas con DataStore.

El registro del 21 de octubre de 2026 documenta compilación, análisis estático, comprobaciones de lógica y apertura en un dispositivo Android. También identifica recorridos de interfaz pendientes de ejecución.

La compilación y el análisis estático no sustituyen las pruebas de interacción en dispositivo.

### Pruebas automatizadas y cobertura

JaCoCo 0.8.13 con umbral de **80% de líneas** en los tres módulos. Comandos (PowerShell):

```powershell
.\gradlew.bat :app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification
cd backend/catalogo-service;     .\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification
cd backend/participacion-service; .\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification
```

`postgresTest` y `localFlowTest` son tareas separadas (requieren PostgreSQL) y no entran en la cobertura.
Informes: `app/build/reports/jacoco/jacocoDebugUnitTestReport/` y `backend/*/build/reports/jacoco/test/`.

**Resultados actuales posteriores al retiro de Crossref (2026-11-30):** suites completas
ejecutadas con `--rerun-tasks`, sin filtros; 138 pruebas, 0 fallos/errores/omitidas.

| Módulo | Suites / pruebas | Líneas | Ramas | Umbral 80% LINE |
|---|---|---|---|---|
| Android (alcance lógico JVM debug) | 10 / 69 | 802/857 = **93,58%** | 577/753 = 76,63% | Pasó |
| Catálogo | 3 / 13 | 27/31 = **87,10%** | 6/6 = 100% | Pasó |
| Participación | 4 / 56 | 133/135 = **98,52%** | 56/74 = 75,68% | Pasó |
| **Total, suma de contadores** | **17 / 138** | **962/1023 = 94,04%** | **639/833 = 76,71%** | **3/3 pasan** |

Sin umbral de ramas; CRUD manual release no incluido en la medición JVM.
[Comandos, XML, logs y límites actuales](docs/validacion/cierre-release/Postretiro-verificacion.md).

Cifras históricas anteriores al retiro de bibliografía (contadores absolutos JaCoCo; detalle
en [ESTADO.md](docs/validacion/cobertura/ESTADO.md)). No son una medición de las fuentes actuales:

| Módulo | Pruebas | Líneas | Ramas |
|---|---|---|---|
| Android, alcance lógico | 94 | 959/1024 = **93,65%** | 771/980 = 78,67% |
| Android, alcance lógico más las 3 pantallas Compose excluidas* | 94 | 959/1256 = 76,35% | 771/1128 = 68,35% |
| Catálogo | 13 | 27/31 = **87,10%** | 6/6 = 100% |
| Participación | 56 | 133/135 = **98,52%** | 56/74 = 75,68% |
| Total (alcance lógico, suma de contadores) | 163 | 1119/1190 = **94,03%** | 833/1060 = 78,58% |

\* Sin excluir `BibliografiaScreen`, `ParticipacionModales` y `RespaldoAporteSelector`; mantiene las demás
exclusiones. No hay medición sin ninguna exclusión. Ramas sin umbral.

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

## Alcance y limitaciones

- El catálogo utiliza información sintética para demostración.
- La aplicación no reemplaza los canales institucionales del CIM UC.
- No incluye autenticación ni registro de cuentas.
- No envía correos ni solicitudes a sistemas institucionales.
- No ejecuta evaluaciones administrativas.
- Las postulaciones se guardan en PostgreSQL local con datos ficticios; los contactos y aportes no se almacenan.
- No utiliza servicios productivos; las bases y los servicios son locales y académicos.
- Las fotografías de proyectos son opcionales; la muestra asigna dos JPG ilustrativos a Materiales reciclados y Eficiencia de procesos. Ambos recursos están incluidos en el repositorio y no documentan proyectos reales de CIM UC.
- La cobertura completa de interacción y adaptación visual requiere finalizar las pruebas pendientes. *(Histórico. 2026-11-29: flujos del refactor verificados en emulador en 4.6 y APK release en 4.7; lo no verificado figura en [Límites conocidos](#límites-conocidos).)*

### Límites conocidos

- **API externa mediante Retrofit pendiente tras retirar Crossref; el backend propio no
  sustituye este requisito.** No se integró una API de reemplazo.
- SAF: no se verificó en dispositivo el fallo de lectura (cubierto por pruebas JVM).
- No se probó en tiempo de ejecución que release bloquee el texto plano hacia otros hosts; solo se revisó la configuración compilada.
- Sin minify/R8 y con `allowBackup="true"`.
- Postulaciones sin idempotencia: reintentar tras una interrupción podría duplicar la solicitud.
- La APK release depende de backends activos en la PC vía `10.0.2.2`; no está verificada en teléfono físico.

## Etapa 4.3 — gestión remota de solicitudes en Android

### Realizado

- Acceso **Detalle del proyecto → Consultar y gestionar solicitudes**, también para proyectos
  sin cupos: consultar historial no requiere poder crear otra postulación.
- Listado filtrado por proyecto, páginas de 20, actualizar/reintentar manualmente y detalle por UUID.
- Edición de nombre/correo/institución/motivación solo en PENDIENTE, sin cambiar proyecto.
- Cancelación con confirmación: conserva historial; eliminación física con segunda confirmación,
  solo en CANCELADA. Ambas envían la versión consultada; nunca borran un listado completo.
- Errores por campo, 404, conflictos 409 y resultados inciertos. En estos últimos se conserva
  el borrador pero se bloquean escrituras hasta consultar de nuevo; esa consulta advierte
  que descarta cambios locales. Sin reenvío automático ni promesa de idempotencia.
- UI → `SolicitudesViewModel` (StateFlow, propietario de la ruta) →
  `GestionSolicitudesRemotasRepository` → Retrofit → Participación/PostgreSQL → DTO → UI.
  El UUID, estado, fechas y versión vienen del servidor; solo un resultado válido confirma éxito.
- Sin dependencias ni versiones nuevas, cambios de backend o persistencia personal Android.
  El borrador vive en memoria y no se garantiza recuperación tras muerte del proceso.

### Comprobado

- `assembleDebug` y `lintDebug`: correctos; lint **0 errores / 9 advertencias existentes**.
- **30 pruebas JVM aprobadas**: 17 nuevas (9 repositorio, 8 VM) y 13 de regresión del POST
  porque se amplió su interfaz Retrofit compartida. No son cobertura del 80%.
- Emulador: listado/detalle, PUT, conflicto de versión, consulta de recuperación, PATCH,
  descarte de ambas confirmaciones, DELETE y listado vacío. Contrastados por GET/SQL.
  Solo una fixture propia en `appcimuc_participacion_test`, creada por HTTP para esta prueba;
  creación desde Android se conserva acreditada por 4.2, sin repetir ese recorrido.
- Evidencia, UUID, secuencia de versiones, comandos y límites:
  [Informe 4.3](docs/validacion/crud-android-20261129/Informe.md).

### Pendiente

- Cobertura del **80% no acreditada** *(estado en 4.3; superado en 4.5: ver [Pruebas automatizadas y cobertura](#pruebas-automatizadas-y-cobertura))*. Parámetros de paginación y fallos HTTP/transporte
  tienen comprobaciones JVM; no se ensayaron múltiples páginas con más de 20 filas en emulador.
- No se repitieron pruebas de IME/fuente ampliada/horizontal, SAF, auditorías anteriores ni suites
  backend. No hay autenticación: usar solo entorno académico local y datos ficticios.
- Arranque de los servicios: reutilizar las instrucciones de [4.2](docs/validacion/postulacion-remota-20261129/Informe.md#conexión-y-arranque),
  comprobando puertos y base de pruebas. No reiniciar PostgreSQL ni usar el ejecutor destructivo de 4.1.

## Etapa 4.5 — diagnóstico inicial de cobertura

- Realizado: revisión acotada de configuración y pruebas de Android, Catálogo y Participación.
- Comprobado: los tres listados de tareas Gradle offline terminaron correctamente; no hay
  herramienta de cobertura configurada. No se ejecutaron tests, servicios ni emuladores.
- Pendiente: autorizar JaCoCo y obtener una línea base por módulo; **80% no medido/no acreditado**. *(Histórico: medido en Paso A y superado en Opción C, 2026-11-29.)*
  [Estado, comandos y próximo paso](docs/validacion/cobertura/ESTADO.md).

### Etapa 4.5 — Paso A: medición inicial JaCoCo

- Realizado: JaCoCo 0.8.12 (plugin Gradle `jacoco`) en `app`, Catálogo y Participación; solo `build.gradle.kts`.
- Comprobado: Android 51 pruebas, Catálogo 13, Participación 47, sin fallos. Líneas/ramas:
  Android 47,85%/34,98%; Catálogo 87,10%/100%; Participación 89,63%/74,32%; total 52,67%/37,19%.
- Pendiente: Paso B (pruebas para brechas medidas). **80% no alcanzado en Android ni en total.** *(Histórico: alcanzado en Opción C, 2026-11-29.)*
  [Comandos, exclusiones y límites](docs/validacion/cobertura/ESTADO.md).

### Etapa 4.5 — Paso B: JaCoCo 0.8.13 y pruebas de brechas

- Realizado: JaCoCo 0.8.13; 30 pruebas Android (preferencias, restauración, contacto, explorar) y 9 en
  Participación (404/405/409/415/500 y rutas del controlador). Sin cambios de producción.
- Comprobado: Android 81, Catálogo 13, Participación 56 pruebas, 0 fallos. Líneas: Android 73,37%,
  Catálogo 87,10%, Participación 98,52%, total 76,09%.
- Pendiente: decidir opción para Android (ver ESTADO.md); umbral `jacocoTestCoverageVerification` no agregado. *(Histórico: opción C elegida; umbral 80% de líneas agregado y verificado en los 3 módulos, 2026-11-29.)*

### Etapa 4.5 — Opción C: extracción, exclusiones y umbral

- Realizado: lógica no visual de Bibliografía, hojas de participación y respaldo SAF movida a
  `viewmodel`/`repository`; 13 pruebas nuevas; excluidas solo las 3 pantallas que quedaron Compose puro.
- Comprobado: 94/13/56 pruebas sin fallos. Líneas: Android 93,65% (76,35% alcance lógico más las 3 pantallas Compose excluidas),
  Catálogo 87,10%, Participación 98,52%. Umbral 80% LINE pasa y falla con mínimo 0,99.
- Pendiente: verificación visual en emulador de las pantallas modificadas. *(Histórico: hecha en 4.6, 2026-11-29; 6 flujos pasaron, sin fallos; límites en [Límites conocidos](#límites-conocidos).)*

### Cierre funcional release — 2026-11-30 (histórico, anterior al retiro)

- Realizado: recorrido desde la APK release existente de 4.7, sin reconstruir ni cambiar código.
- Comprobado: CRUD completo contrastado GET/SQL, cupos 2 intactos, error con conservación de
  campos y reintento manual, consulta Crossref, selección/reemplazo/quitar SAF y avisos de
  simulación en contacto/aporte. Única solicitud propia eliminada; servicios restaurados.
- Pendiente: destino editorial del DOI, bloqueado por primer uso/condiciones de Chrome.
  **Cierre parcial**, no aprobado integralmente. Bibliografía fue una propuesta autorizada;
  no se acredita como exigencia curricular sin la rúbrica original.
- [APK, hash, resultados reales, incidencias y evidencias](docs/validacion/cierre-release/Informe.md).

### Retiro de bibliografía externa — 2026-11-30

- Realizado: retirada por autorización explícita la funcionalidad completa de bibliografía,
  incluyendo acceso, ruta, pantalla, cliente Crossref, apertura DOI y pruebas específicas.
  Retrofit/Gson se conservan para las solicitudes; SAF/contacto/aportes no cambian.
- El pendiente DOI del cierre anterior queda fuera del nuevo alcance por retiro, **no aprobado
  ni ejecutado**. Las evidencias históricas se conservan sin reescribir resultados.
- Comprobado: nueva APK release compilada; pruebas restantes compiladas sin ejecutarlas;
  Explorar sin acceso externo, tres pestañas y navegación a proyecto/contacto/hojas verificadas
  en emulador. No se repitió el CRUD completo ni la medición de cobertura sobre este binario.
- Verificación y nueva APK: [registro de retiro](docs/validacion/cierre-release/Retiro-bibliografia.md).

### Verificación posterior al retiro — 2026-11-30

- Realizado: pruebas restantes, reportes/umbrales JaCoCo de los tres módulos, firma y hash;
  CRUD completo desde la APK release posterior al retiro, contrastado GET/SQL.
- Comprobado: 69/13/56 pruebas sin fallos; umbral de líneas 80% pasó en los tres módulos.
  APK `app/build/outputs/apk/release/app-release.apk`, SHA-256
  `f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e`,
  firma v2 válida. Misma APK extraída del emulador. Sin reconstrucción ni cambios de código.
  Única solicitud propia creada/editada/cancelada/eliminada desde UI; GET final 404, SQL 0;
  cupos intactos y servicios restaurados.
- **Pendiente: requisito de API externa mediante Retrofit tras retirar Crossref. El backend
  propio NO lo sustituye.** No se integra otra API en esta etapa ni se acredita cumplimiento
  académico integral. Cobertura JVM no equivale a cobertura visual/release completa.
- [Resultados actuales, firma, CRUD y evidencias](docs/validacion/cierre-release/Postretiro-verificacion.md).
