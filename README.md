# AppCIMUC

Aplicación Android para explorar proyectos, capacidades de investigación y desarrollo e integrantes del Centro UC de Innovación en Madera (CIM UC).

Permite buscar contenidos, consultar sus relaciones y completar solicitudes simuladas de contacto, participación y aporte de información.

El proyecto corresponde a un MVP académico desarrollado para la asignatura **DSY1105 · Desarrollo de Aplicaciones Móviles**. Utiliza datos sintéticos y no realiza trámites ni envíos a sistemas institucionales.

> **Actualización 4.3 (2026-11-29):** postulación debug usa el backend académico local
> y ahora permite consultar, editar, cancelar y eliminar solicitudes. Los apartados históricos
> que describen postulación solo simulada/sin servidor corresponden al MVP anterior;
> contacto y aportes sí siguen simulados. Ver [alcance y evidencia 4.3](docs/validacion/crud-android-20261129/Informe.md).

## Objetivo

Facilitar el descubrimiento y consulta de información sobre proyectos y capacidades de innovación en madera mediante una experiencia móvil clara.

La aplicación permite identificar proyectos de interés, conocer sus capacidades y equipo asociado y expresar interés en colaborar mediante formularios simulados.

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

La confirmación es simulada y no modifica los cupos ni incorpora integrantes al proyecto.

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

Las funciones actuales utilizan datos y recursos locales y no requieren un servidor.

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

### Dispositivo físico

Activar las opciones de desarrollador y la depuración correspondiente.

Puede utilizarse:

- Conexión USB, autorizando el computador desde el teléfono.
- Depuración inalámbrica, si el dispositivo la admite.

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

Cierre técnico EP3: [posición corregida, transición existente y pendientes táctiles/SAF](docs/validacion/ep3-cierre/Informe.md). Incluye evidencia nueva y límites; no declara EP3 al 100% ni cobertura del 80%.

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

## Alcance y limitaciones

- El catálogo utiliza información sintética para demostración.
- La aplicación no reemplaza los canales institucionales del CIM UC.
- No incluye autenticación ni registro de cuentas.
- No envía correos ni solicitudes reales.
- No ejecuta evaluaciones administrativas.
- No almacena permanentemente contactos, postulaciones o aportes.
- No utiliza bases de datos ni servicios productivos.
- Las fotografías de proyectos son opcionales; la muestra asigna dos JPG ilustrativos a Materiales reciclados y Eficiencia de procesos. Ambos recursos están incluidos en el repositorio y no documentan proyectos reales de CIM UC.
- La cobertura completa de interacción y adaptación visual requiere finalizar las pruebas pendientes.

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

- Cobertura del **80% no acreditada**. Parámetros de paginación y fallos HTTP/transporte
  tienen comprobaciones JVM; no se ensayaron múltiples páginas con más de 20 filas en emulador.
- No se repitieron pruebas de IME/fuente ampliada/horizontal, SAF, auditorías anteriores ni suites
  backend. No hay autenticación: usar solo entorno académico local y datos ficticios.
- Arranque de los servicios: reutilizar las instrucciones de [4.2](docs/validacion/postulacion-remota-20261129/Informe.md#conexión-y-arranque),
  comprobando puertos y base de pruebas. No reiniciar PostgreSQL ni usar el ejecutor destructivo de 4.1.

## Etapa 4.4 — Bibliografía externa · Crossref

### Realizado

- Acceso desde **Explorar → Bibliografía externa · Crossref**, sin alterar catálogo, filtros,
  contacto, aportes ni gestión de solicitudes de 4.3.
- Consulta pública HTTPS fija: `GET https://api.crossref.org/works` con
  `query.title=cross laminated timber`, `rows=5`, `select=DOI,title,published`.
  Sin credenciales, buscador, paginación, backend, persistencia ni dependencias nuevas.
- Hasta cinco referencias con título, año disponible, fuente Crossref y DOI disponible.
  El enlace se construye únicamente sobre `https://doi.org/`; no se confía en URLs arbitrarias.
  Ausencia de aplicación compatible/bloqueo del sistema se comunica sin cerrar la app.
- Aviso explícito de referencias externas, sin afiliación ni selección institucional CIM UC.
  No se solicitan ni reproducen resúmenes/textos completos. El aviso de contenido sintético del
  contenedor se conserva por defecto en las pantallas anteriores, pero no se aplica a bibliografía real.
- Estados de carga/resultados/vacío/error, campos opcionales tolerados y respuesta malformada
  diferenciada de `items: []`. Una consulta inicial por VM; resultados en memoria al rotar.
- Repositorio compartido por proceso: una petición simultánea y al menos un segundo después
  de finalizar antes de otra. Respeta `Retry-After` en segundos o fecha HTTP; 429 sin valor válido
  espera 60 segundos. La UI muestra contador y fecha/hora estimada, bloqueando el botón hasta
  vencer la espera. **Nunca reintenta automáticamente**, tampoco al recuperar red.

### Comprobado

- Compilación y lint correctos: **0 errores / 9 advertencias existentes**.
- **21 pruebas nuevas aprobadas**: 13 repositorio/conversión/HTTP/frecuencia, 5 VM y 3 de apertura
  mediante lanzador doble. Solo se ejecutaron estas clases; no se repitieron suites previas.
- Android real en emulador: cinco referencias, años opcionales, carga del reintento observada,
  desconexión controlada, error persistente tras restaurar red y éxito solo al tocar Reintentar.
  Resultados conservados al rotar con red deshabilitada; ajustes originales restaurados.
- Abrir DOI lanzó Chrome con HTTPS; su configuración inicial impidió acreditar la página editorial.
  No se aceptaron condiciones ni se añadieron cuentas/cambiaron preferencias del navegador.
- Evidencia y límites: [Informe 4.4](docs/validacion/bibliografia-externa-20261129/Informe.md).

### Pendiente y defensa

- Completar la apertura hasta la página del DOI con un navegador ya configurado por el usuario.
- 429/Retry-After, vacío, JSON malformado y ausencia de manejador se verificaron con dobles JVM,
  no provocando esos escenarios contra Crossref real ni retirando aplicaciones del emulador.
- **Cobertura del 80% no acreditada**. Sin prueba de muerte de proceso ni persistencia prometida.
- Flujo oral: acción en Explorar → ruta/VM → repositorio limita y consulta → Gson conserva tipos
  JSON → conversión de metadatos → UiState/StateFlow → Compose. El contador habilita el botón;
  solo la pulsación manual produce otro GET. Los DOI salen al navegador, no al backend local.

## Etapa 4.5 — diagnóstico inicial de cobertura

- Realizado: revisión acotada de configuración y pruebas de Android, Catálogo y Participación.
- Comprobado: los tres listados de tareas Gradle offline terminaron correctamente; no hay
  herramienta de cobertura configurada. No se ejecutaron tests, servicios ni emuladores.
- Pendiente: autorizar JaCoCo y obtener una línea base por módulo; **80% no medido/no acreditado**.
  [Estado, comandos y próximo paso](docs/validacion/cobertura/ESTADO.md).

### Etapa 4.5 — Paso A: medición inicial JaCoCo

- Realizado: JaCoCo 0.8.12 (plugin Gradle `jacoco`) en `app`, Catálogo y Participación; solo `build.gradle.kts`.
- Comprobado: Android 51 pruebas, Catálogo 13, Participación 47, sin fallos. Líneas/ramas:
  Android 47,85%/34,98%; Catálogo 87,10%/100%; Participación 89,63%/74,32%; total 52,67%/37,19%.
- Pendiente: Paso B (pruebas para brechas medidas). **80% no alcanzado en Android ni en total.**
  [Comandos, exclusiones y límites](docs/validacion/cobertura/ESTADO.md).

### Etapa 4.5 — Paso B: JaCoCo 0.8.13 y pruebas de brechas

- Realizado: JaCoCo 0.8.13; 30 pruebas Android (preferencias, restauración, contacto, explorar) y 9 en
  Participación (404/405/409/415/500 y rutas del controlador). Sin cambios de producción.
- Comprobado: Android 81, Catálogo 13, Participación 56 pruebas, 0 fallos. Líneas: Android 73,37%,
  Catálogo 87,10%, Participación 98,52%, total 76,09%.
- Pendiente: decidir opción para Android (ver ESTADO.md); umbral `jacocoTestCoverageVerification` no agregado.

### Etapa 4.5 — Opción C: extracción, exclusiones y umbral

- Realizado: lógica no visual de Bibliografía, hojas de participación y respaldo SAF movida a
  `viewmodel`/`repository`; 13 pruebas nuevas; excluidas solo las 3 pantallas que quedaron Compose puro.
- Comprobado: 94/13/56 pruebas sin fallos. Líneas: Android 93,65% (76,35% sin exclusiones nuevas),
  Catálogo 87,10%, Participación 98,52%. Umbral 80% LINE pasa y falla con mínimo 0,99.
- Pendiente: verificación visual en emulador de las pantallas modificadas.
