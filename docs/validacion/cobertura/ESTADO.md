# Etapa 4.5 — diagnóstico inicial de cobertura (2026-11-29)

## Estado real

Git limpio al iniciar. Revisión acotada de Gradle, inventario de pruebas y lógica pertinente;
sin leer informes históricos extensos, ejecutar tests, emuladores, servicios o bases de datos.
**No existe medición actual ni se acredita el 80%. Falta medición, no significa cobertura 0%.**

| Módulo/build | Pruebas configuradas e identificadas | Cobertura |
|---|---|---|
| Android `app` | JUnit 4, coroutines-test, MockWebServer; siete clases JVM (repositorios/VM remotos y apertura DOI). Sin fuentes `src/androidTest` encontradas. | Sin JaCoCo/Kover ni cobertura Android habilitada; solo `testDebugUnitTest`, sin informe. |
| Catálogo `backend/catalogo-service` | JUnit Jupiter; cuatro clases: modelo/DTO, servicio, MVC y PostgreSQL. `test` excluye postgres; `postgresTest` separado. | Sin herramienta/informe de cobertura. |
| Participación `backend/participacion-service` | JUnit Jupiter; cinco clases: servicio, cliente HTTP, MVC, CRUD PostgreSQL y persistencia. `test`, `postgresTest` y recorrido externo `localFlowTest` separados. | Sin herramienta/informe; el recorrido externo tampoco mide automáticamente. |

No se reejecutaron suites. Los backends son builds independientes; raíz solo incluye `:app`.

## Comandos y resultados de este diagnóstico

- `git status --short` y `git diff --stat`: sin cambios iniciales; etapas previas conservadas.
- Búsqueda de `jacoco|kover|[Cc]overage|[Tt]estCoverage` en `*.kts`/`*.properties`: sin coincidencias.
- Desde raíz: `.\gradlew.bat :app:tasks --all --offline --console=plain` → **BUILD SUCCESSFUL**, 2 s, salida 0.
- Desde `backend/catalogo-service`: `.\gradlew.bat tasks --all --offline --console=plain` → **BUILD SUCCESSFUL**, 10 s, salida 0.
- Desde `backend/participacion-service`: mismo comando → **BUILD SUCCESSFUL**, 10 s, salida 0.
- Los listados confirman las tareas de pruebas anteriores y ninguna tarea JaCoCo/Kover/coverage.
  Listar tareas no ejecuta las pruebas ni inicia las aplicaciones. No se instaló herramienta alguna.

**Medición no ejecutable actualmente:** faltan instrumentación y tareas de informe. No se
puede deducir cobertura de los conteos de tests, resultados previos o pruebas manuales.

## Lógica prioritaria sin pruebas Gradle dedicadas identificadas

1. Android `viewmodel/ContactoViewModel.kt` / `ContactoUiState.kt`: validación y transiciones
   formulario→resumen→edición→confirmación, sin referencias en los tests integrados revisados.
2. Android `viewmodel/ExplorarUiState.kt` / `ExplorarEstadoGuardado.kt`: filtros, normalización,
   vacíos y restauración; sin pruebas integradas identificadas.
3. Android `viewmodel/MainViewModel.kt` / `repository/PreferenciasFiltrosRepository.kt`:
   precedencia de restauración, errores/reintentos y escrituras concurrentes; sin suite dedicada.
4. Android `repository/AppRepository.kt`: relaciones/IDs desconocidos; usado indirectamente,
   sin suite dedicada.
5. Participación `controller/ApiExceptionHandler.kt`: probado parcialmente mediante MVC, pero
   sin casos específicos 405/415/500 genérico identificados; el 500 del cliente es otra capa.

Catálogo ya prueba su lógica principal y el 404 mediante MVC: no se identificó una clase
prioritaria completa sin pruebas. Falta medir ramas. Esta lista no descarta harness históricos
externos ni demuestra porcentajes de cobertura indirecta.

## Próximo paso propuesto — todavía NO aplicado

Autorizar **JaCoCo 0.8.12** mediante plugin Gradle `jacoco`, compatible con Java 17 Android/21
backend, Kotlin 2.0.21, AGP 8.7.3 y Gradle 8.9 existentes, sin cambiarlos ni añadir dependencias
de producción. Fijar `toolVersion`; no se ha instalado ni validado ejecutándolo aquí.

- `app/build.gradle.kts`: instrumentar tareas JVM `Test`; añadir `jacocoDebugUnitTestReport`
  dependiente de `testDebugUnitTest`, datos de ejecución, clases Kotlin/Java debug reales,
  fuentes `src/main/java` e informes XML/HTML. Sin instrumentación de dispositivo.
- `backend/catalogo-service/build.gradle.kts` y `backend/participacion-service/build.gradle.kts`:
  mismo plugin/versión; `jacocoTestReport` dependiente de `test`, XML/HTML sobre `sourceSets.main`.
  No ejecutar PostgreSQL/recorrido externo para esta línea base.
- Medir suites JVM completas, no la última selección `--tests`; informar líneas/ramas por
  módulo y separar código generado sin excluir lógica propia. Acordar métrica antes del 80%.
- Comandos futuros, **no ejecutados**: raíz `:app:jacocoDebugUnitTestReport`; desde cada backend
  `jacocoTestReport`, usando sus wrappers. Después, según informe, añadir
  `app/src/test/java/com/example/appcimuc/viewmodel/{ContactoViewModelTest,ExplorarLogicaTest,MainViewModelTest}.kt`,
  `app/src/test/java/com/example/appcimuc/repository/PreferenciasFiltrosRepositoryTest.kt` y, según
  informe, `backend/participacion-service/src/test/kotlin/com/example/appcimuc/participacion/controller/ApiExceptionHandlerTest.kt`.

Solo documentación modificada en este diagnóstico: este archivo, referencia breve en README y
DevLog local (ignorado por Git). Sin cambios Gradle/producción, borrados, commits ni push.
Commit sugerido, no realizado: `docs: registra diagnostico inicial de cobertura por modulo`.

---

# Etapa 4.5 — Paso A: configuración JaCoCo y medición inicial (2026-11-29)

**Aplicado:** JaCoCo 0.8.12 vía plugin Gradle `jacoco` (incluido en Gradle, sin dependencias
nuevas). Solo se editaron los tres `build.gradle.kts`. Sin pruebas nuevas, sin cambios de
producción, sin cambios de versiones, sin emuladores/servicios/bases, sin commits ni push.
El borrador `etapa-4.5-jacoco.patch` mencionado en la sesión anterior **no existe** en el repositorio;
la configuración se escribió y ajustó con la salida real de Gradle.

## Versiones verificadas (salida real)

| Elemento | Valor | Fuente |
|---|---|---|
| JDK launcher/daemon | Temurin 21.0.11+10-LTS | `./gradlew -version` |
| Gradle | 8.9 (los tres wrappers) | `gradle-wrapper.properties`, `-version` |
| AGP / Kotlin Android | 8.7.3 / 2.0.21 | `build.gradle.kts` raíz |
| Kotlin backends / toolchain | 2.0.21 / Java 21 | `backend/*/build.gradle.kts` |
| JaCoCo | 0.8.12 (`toolVersion` fijado) | los tres builds |

Compatibilidad: las tres ejecuciones instrumentaron y generaron informes sin errores de
versión de class file; no fue necesario tocar versiones.

## Comandos reproducibles

```
# raíz
./gradlew :app:jacocoDebugUnitTestReport
# backend/catalogo-service
./gradlew test jacocoTestReport
# backend/participacion-service
./gradlew test jacocoTestReport
```

No se ejecutaron `postgresTest` ni `localFlowTest`. El informe backend usa solo `build/jacoco/test.exec`.

## Configuración

- `app`: agente JaCoCo en tareas `Test` (`includeNoLocationClasses`, excluye `jdk.internal.*`);
  `jacocoDebugUnitTestReport` depende de `testDebugUnitTest`. Datos: `app/build/jacoco/testDebugUnitTest.exec`.
  Clases: `build/tmp/kotlin-classes/debug` y `build/intermediates/javac/debug/compileDebugJavaWithJavac/classes`
  (esta última solo contiene `BuildConfig`, excluido). Fuentes: `src/main/java`, `src/main/kotlin`.
- Backends: `jacocoTestReport` depende solo de `test`; clases de `sourceSets.main`.

## Alcance y exclusiones (verificadas en el XML)

Incluido: ViewModels, UiState/validaciones, filtros, preferencias, repositorios, cliente HTTP,
modelos y DTO (Android); servicios, controladores, manejadores de error, cliente HTTP, modelos y
DTO (backends). Ningún elemento se excluyó por baja cobertura.

| Exclusión | Motivo |
|---|---|
| `R`, `R$*`, `BuildConfig`, `Manifest*`, `ComposableSingletons*` | Código generado |
| `MainActivity*` | Punto de entrada Android sin lógica (solo `setContent`) |
| `ui/theme/**` | Tema: constantes de color/tipografía/formas |
| `ui/navigation/AppNavHostKt*` y pantallas `CatalogoLayout`, `CimComponents`, `ContactoScreen`, `DetalleCapacidadScreen`, `DetalleIntegranteScreen`, `DetalleProyectoScreen`, `ExplorarScreen`, `HomeScreen`, `RecursoProyectoDialog`, `SolicitudesScreen` | Compose declarativo; se valida con UI/manual, no con JVM |
| `*Application*` (backends) | Arranque Spring (`main`/`runApplication`) |

**Se mantienen medidos aunque contienen Compose**, porque mezclan lógica propia que JaCoCo no
puede separar por método: `ui/BibliografiaScreen.kt` (`intentarAbrirDoi`, ya probado),
`ui/ParticipacionModales.kt` (`camposModal`), `ui/RespaldoAporteSelector.kt` (`leerRespaldoLocal`,
validación SAF) y `ui/navigation/Routes`. Comprobado en el XML: no aparece ninguna clase excluida
y sí las cuatro anteriores.

## Pruebas ejecutadas (desde `build/test-results`)

| Módulo | Suites | Pruebas | Fallos/errores/omitidas |
|---|---|---|---|
| Android `testDebugUnitTest` | 7 | 51 | 0/0/0 |
| Catálogo `test` | 3 | 13 | 0/0/0 |
| Participación `test` | 3 | 47 | 0/0/0 |

## Resultados (contadores LINE/BRANCH absolutos del XML)

| Módulo | Líneas cubiertas/total | Líneas % | Ramas cubiertas/total | Ramas % |
|---|---|---|---|---|
| Android | 601/1256 (655 sin cubrir) | 47,85% | 495/1415 (920 sin cubrir) | 34,98% |
| Catálogo | 27/31 (4) | 87,10% | 6/6 (0) | 100,00% |
| Participación | 121/135 (14) | 89,63% | 55/74 (19) | 74,32% |
| **Total (suma de contadores)** | 749/1422 (673) | **52,67%** | 556/1495 (939) | **37,19%** |

Clases con más líneas sin cubrir (nivel clase JaCoCo):

- Android: `viewmodel.MainViewModel` 99 (archivo `MainViewModel.kt` 130 con lambdas),
  `ui.ParticipacionModalesKt$HojaParticipacion$6$3` 79, `ui.ParticipacionModalesKt` 57,
  `ui.RespaldoAporteSelectorKt` 49, `viewmodel.ExplorarUiState` 33. También a 0%: `ContactoViewModel`
  (27), `ExplorarEstadoGuardadoKt` (22), `PreferenciasFiltrosRepository` y sus clases internas.
- Catálogo: solo `model.ProyectoReferencia` tiene líneas sin cubrir (4).
- Participación (solo 4 clases con faltantes): `controller.ApiExceptionHandler` 6 (5 ramas),
  `controller.SolicitudController` 6, `service.SolicitudService` 1 (5 ramas), `model.Solicitud` 1.

**80%: no alcanzado en Android ni en el total; no acreditado.** Catálogo y Participación superan
80% en líneas, pero Participación queda en 74% de ramas. Falta acordar si la meta es líneas, ramas o ambas.

## Límites

- JaCoCo 0.8.12 no filtra el bytecode generado por el compilador Compose (filtros añadidos en 0.8.13).
  Los tres archivos `ui` mixtos aportan 292 líneas/487 ramas sin cubrir (paquete `ui`: 3/295 líneas).
  Dato informativo, no métrica oficial: Android sin los paquetes `ui` sería 598/956 líneas (62,6%).
  No se actualizó a 0.8.13 porque no fue autorizado.
- Solo pruebas JVM locales; sin `androidTest`, dispositivo ni PostgreSQL. La cobertura de
  `postgresTest`/`localFlowTest` no está incluida.
- Las interfaces Spring Data no generan líneas propias y no aparecen en el informe.

## Rutas de informes (generados, no versionados)

- `app/build/reports/jacoco/jacocoDebugUnitTestReport/{html/index.html,jacocoDebugUnitTestReport.xml}`
- `backend/catalogo-service/build/reports/jacoco/test/{html/index.html,jacocoTestReport.xml}`
- `backend/participacion-service/build/reports/jacoco/test/{html/index.html,jacocoTestReport.xml}`

## Siguiente paso — Paso B (no aplicado)

Pruebas JVM para las brechas medidas, en este orden: `ContactoViewModel`/`ContactoUiState`
(validación y transiciones); `ExplorarUiState`/`ExplorarEstadoGuardado` (filtros y restauración);
`MainViewModel`/`PreferenciasFiltrosRepository` (preferencias); Participación `ApiExceptionHandler`
con respuestas 405/415/500 y ramas restantes de `SolicitudService`. Volver a medir con los mismos comandos.
Decidir aparte, con permiso, si se evalúa JaCoCo 0.8.13 o se mueve lógica fuera de los archivos `ui` mixtos.

---

# Etapa 4.5 — Paso B: JaCoCo 0.8.13 y pruebas de brechas (2026-11-29)

**Aplicado:** `toolVersion` 0.8.12 → **0.8.13** en los tres `build.gradle.kts` (único cambio de
versión, autorizado). Pruebas nuevas solo en `src/test`. Sin cambios de producción, sin nuevas
dependencias, sin exclusiones nuevas, sin emuladores/servicios/`postgresTest`, sin commits ni push.

## 1. Cambio a 0.8.13 (antes de añadir pruebas)

Compatible con Gradle 8.9 + JDK 21.0.11: `./gradlew :app:jacocoDebugUnitTestReport --rerun-tasks`
→ BUILD SUCCESSFUL, 51 pruebas, 0 fallos. Mismo alcance, mismas 51 pruebas, mismas líneas cubiertas:

| Android | Líneas cubiertas/total | Ramas cubiertas/total |
|---|---|---|
| 0.8.12 | 601/1256 (47,85%) | 495/1415 (34,98%) |
| 0.8.13 | 601/1239 (48,51%) | 503/1120 (44,91%) |
| Diferencia | **−17 líneas** dejan de contarse | **−295 ramas** dejan de contarse |

El filtro de Compose afecta casi solo a ramas (parámetros `$changed`/`$default` del compilador);
las líneas de los tres archivos `ui` mixtos siguen contando (281 en el paquete `ui`). Catálogo no varió
en líneas (27/31) con 0.8.13.

## 2. Pruebas añadidas (comportamiento, no getters)

| Archivo | Casos | Qué verifica |
|---|---|---|
| `app/src/test/.../viewmodel/MainViewModelTest.kt` | 11 | Sin repositorio (error, solo sesión); restauración de filtros válidos sin escribir; filtros obsoletos → Todos; tarea restaurada prevalece sobre disco; edición antes de terminar la lectura; error de lectura y reintento; activar/desactivar recordar; fallo de guardado sin confirmar y reintento con filtros actuales; bloqueo durante guardado; búsqueda por tipo, truncado a 500, limpieza aislada; IDs desconocidos |
| `app/src/test/.../repository/PreferenciasFiltrosRepositoryTest.kt` | 5 | DataStore real en archivo temporal: valores por defecto, persistencia entre instancias, reemplazo de filtros; desactivar borra filtros; no expone filtros sin recordar; errores se propagan |
| `app/src/test/.../repository/DataStoreFalso.kt` | — | Doble en memoria con fallos/pausas deterministas (usa `datastore-preferences-core` ya presente) |
| `app/src/test/.../viewmodel/ContactoViewModelTest.kt` | 7 | Proyecto desconocido; tres errores; revalidación por campo; formatos de correo; flujo formulario→resumen→edición→confirmación con recorte, bloqueo y limpieza; resumen inconsistente vuelve al formulario; fábrica |
| `app/src/test/.../viewmodel/ExplorarLogicaTest.kt` | 7 | Filtros AND y normalización; propiedades por pestaña; catálogo vacío vs sin resultados; `SavedStateHandle`: sin marca, ida y vuelta, entradas manipuladas saneadas; prioridad de restauración |
| `backend/participacion-service/src/test/.../controller/SolicitudControllerRespuestasTest.kt` | 9 | Listar (defaults/filtro), obtener + 404, editar + 409 optimista, cancelar + 409 dominio, eliminar 204 + versión inválida, **405**, **415**, **500** genérico sin filtrar detalle, mensajes por campo genéricos |

**Defectos:** ninguna prueba nueva falló contra el código existente; no se detectó defecto de producción.

## 3. Medición final (JaCoCo 0.8.13, contadores absolutos)

Pruebas: Android 11 suites/**81** (51 + 30), Catálogo 3/**13**, Participación 4/**56** (47 + 9); 0 fallos/errores/omitidas.

| Módulo | Líneas cubiertas/total | Líneas % | Ramas cubiertas/total | Ramas % |
|---|---|---|---|---|
| Android | 909/1239 (330 sin cubrir) | **73,37%** | 718/1120 (402) | 64,11% |
| Catálogo | 27/31 (4) | **87,10%** | 6/6 (0) | 100,00% |
| Participación | 133/135 (2) | **98,52%** | 56/74 (18) | 75,68% |
| **Total (suma de contadores)** | 1069/1405 (336) | **76,09%** | 780/1200 (420) | 65,00% |

Clases con más líneas sin cubrir:

- Android: `ui.ParticipacionModalesKt$HojaParticipacion$6$3` 78, `ui.ParticipacionModalesKt` 54,
  `ui.RespaldoAporteSelectorKt` 48, `ui.BibliografiaScreenKt$BibliografiaScreen$1` 23,
  `ui.ParticipacionModalesKt$ExitoParticipacion$1$2` 14. La primera no‑UI es `MainViewModel$Companion$factory$1` (6, requiere `Context`).
- Catálogo: solo `model.ProyectoReferencia` (4).
- Participación: solo `model.Solicitud` (1) y `service.SolicitudService` (1). Ramas pendientes:
  `HttpCatalogoClient` 8, `SolicitudService` 5, `ApiExceptionHandler` 4 (`when` sobre `String` compila
  a `hashCode`+`equals`; parte son ramas de colisión inalcanzables), `SolicitudDto$Companion` 1.

**80% de líneas: cumplido en Catálogo y Participación; NO en Android (73,37%) ni en el total (76,09%).**
Por eso **no se agregó `jacocoTestCoverageVerification`** (paso 4 condicionado).

## Opciones para Android (ninguna aplicada; requieren decisión)

Alcance actual: 1239 líneas; 80% exige 992 cubiertas (faltan **83**). Fuera del paquete `ui` quedan solo
**47** líneas sin cubrir: aun cubriéndolas todas, Android llegaría a 956/1239 = **77,2%**. El 80% exige
cubrir al menos 36 líneas de los archivos Compose mixtos.

| Opción | Cambio | Android líneas estimado | Costo/riesgo |
|---|---|---|---|
| A. Mantener alcance | Ninguno; meta 80% solo para backends y lógica no UI | 73,37% (hasta ~77% con más pruebas no UI) | No acredita 80% Android |
| B. Excluir `ui/BibliografiaScreen`, `ui/ParticipacionModales`, `ui/RespaldoAporteSelector`, `ui/navigation/Routes` | Solo Gradle | 906/953 = **95,07%** | Pierde de la medición `intentarAbrirDoi`, `camposModal`, `leerRespaldoLocal` (lógica real); contradice “no excluir lógica” |
| C. Mover esa lógica a `viewmodel`/`repository` y luego excluir lo Compose restante | Producción + Gradle | ≈95% (lógica movida medida y probable de probar) | Refactor; requiere permiso |
| D. Pruebas UI Compose en JVM (Robolectric + `ui-test-junit4`) | Dependencias de prueba nuevas | Podría superar 80% sin excluir | Dependencias no autorizadas; más lentas |

Recomendación técnica: **C** (o **B** si no se autorizan cambios de producción), declarando la exclusión.
Con cualquier opción que cumpla, añadir `jacocoTestCoverageVerification` (mínimo LINE 0,80) y comprobar que falle al bajar.

## Comandos (sin cambios)

```
./gradlew :app:jacocoDebugUnitTestReport
cd backend/catalogo-service && ./gradlew test jacocoTestReport
cd backend/participacion-service && ./gradlew test jacocoTestReport
```

Commit sugerido (no realizado): `test(cobertura): sube JaCoCo a 0.8.13 y cubre preferencias, contacto, explorar y respuestas HTTP`.

---

# Etapa 4.5 — Opción C: extracción de lógica no visual, exclusiones y umbral (2026-11-29)

**Autorizado:** opción C. Extracción pura (mismo comportamiento, diseño, navegación y firmas usadas
por la UI), sin dependencias nuevas, sin emuladores/servicios/`postgresTest`, sin commits ni push.

## Lógica movida

| Origen | Lógica | Destino |
|---|---|---|
| `ui/ParticipacionModales.kt` | `CampoModal`, `camposModal(tipo)` (ahora `internal`) | `viewmodel/CamposParticipacion.kt` |
| `ui/ParticipacionModales.kt` | Primer campo con error en orden visual (foco tras intento) | `primerCampoConError()` (mismo archivo) |
| `ui/ParticipacionModales.kt` | Texto del botón (enviando / reintentar / enviar) | `textoBotonParticipacion()` (mismo archivo) |
| `ui/RespaldoAporteSelector.kt` | `leerRespaldoLocal` (SAF) | `repository/RespaldoLocalRepository.kt`: adaptador Android + núcleo puro `comprobarRespaldo()` con el mismo orden de comprobaciones y mensajes |
| `ui/RespaldoAporteSelector.kt` | try/catch de lectura (relanza cancelación) | `leerRespaldoSeguro()`; la selección sigue ocurriendo dentro del bloque protegido |
| `ui/BibliografiaScreen.kt` | `abrirDoi`, `intentarAbrirDoi` | `repository/AperturaDoi.kt` |
| `ui/BibliografiaScreen.kt` | Mensaje por error Crossref, texto de espera, condición “sin resultados” | `viewmodel/BibliografiaTextos.kt` (el formateador de fecha lo sigue entregando la UI) |
| `ui/navigation/Routes.kt` | Sin cambios: su única lógica es `Uri.encode` (Android); reemplazarla cambiaría la codificación | — |

Las funciones públicas de las pantallas no cambiaron. Prueba existente ajustada solo en un import:
`app/src/test/.../ui/BibliografiaEnlaceTest.kt` → `import com.example.appcimuc.repository.intentarAbrirDoi`.

## Pruebas nuevas (13)

- `viewmodel/CamposParticipacionTest` (3): campos y orden por hoja, multilínea, foco al primer error
  según orden visual e ignorando campos ajenos, textos del botón por estado/tipo.
- `viewmodel/BibliografiaTextosTest` (3): mensaje distinto por error y código HTTP; texto de espera
  solo con segundos pendientes, sin formatear si no hay instante; “sin resultados” solo tras consulta exitosa vacía.
- `repository/RespaldoLocalRepositoryTest` (6): PDF/imagen aceptados leyendo 1 byte y cerrando; esquema no
  `content` sin consultar al proveedor; MIME inválido antes de leer nombre/abrir; nombre neutro; flujo nulo o
  ilegible; lectura segura → `null` en fallos y propaga cancelación.
- `repository/AperturaDoiTest` (1): errores distintos de “sin app”/“bloqueado” no se ocultan.

Android 15 suites/**94** pruebas (81 + 13), 0 fallos; existentes siguen pasando (81/81 tras la extracción).

## Exclusiones nuevas (solo Compose declarativo restante)

| Clase(s) | Justificación |
|---|---|
| `ui/BibliografiaScreenKt*` | Solo `BibliografiaScreen` composable: layout, `remember` del aviso de enlace y llamadas a funciones ya probadas |
| `ui/ParticipacionModalesKt*` | Solo composables (`ParticipacionModales`, `HojaParticipacion`, `ExitoParticipacion`): hoja/diálogo, foco, insets, colores y textos fijos |
| `ui/RespaldoAporteSelectorKt*` | Solo composable: lanzador SAF, estado `leyendo` y cableado de callbacks hacia funciones ya probadas |

`ui/navigation/Routes` **sigue medido** (no es Compose): 5 líneas sin cubrir porque `Uri.encode` no corre en JVM sin Robolectric.
Verificado en el XML: solo `Routes` queda del paquete `ui`.

## Medición (JaCoCo 0.8.13, contadores absolutos)

| Android | Líneas | Ramas |
|---|---|---|
| Tras extracción, **sin** exclusiones nuevas | 959/1256 = 76,35% (297 sin cubrir) | 771/1128 = 68,35% (357) |
| **Con** exclusiones nuevas (alcance lógico documentado) | 959/1024 = **93,65%** (65) | 771/980 = **78,67%** (209) |

| Módulo | Pruebas | Líneas | Ramas |
|---|---|---|---|
| Android (alcance lógico) | 94 | 959/1024 = 93,65% | 771/980 = 78,67% |
| Catálogo | 13 | 27/31 = 87,10% | 6/6 = 100% |
| Participación | 56 | 133/135 = 98,52% | 56/74 = 75,68% |
| **Total (suma de contadores)** | 163 | 1119/1190 = **94,03%** | 833/1060 = 78,58% |

Android, más líneas sin cubrir: `repository.RespaldoLocalRepositoryKt` 10 (adaptador `ContentResolver`/`Cursor`),
`MainViewModel$Companion$factory$1` 6 (requiere `Context`), `ParticipacionUiStateKt` 5, `ui.navigation.Routes` 5,
`RespaldoAporteEstadoKt` 4. Backends sin cambios desde el Paso B.

**80% de líneas: cumplido en los tres módulos dentro del alcance documentado.** Ramas no tienen umbral (78,58% total).

## Umbral `jacocoTestCoverageVerification` (80% LINE)

- `app`: `jacocoDebugUnitTestCoverageVerification` (mismas clases/exclusiones/`.exec` que el informe).
- Backends: `jacocoTestCoverageVerification` (solo `test.exec`, excluye `*Application*`).
- Mínimo por defecto 0,80; la propiedad `-PcoberturaMinimaLineas` solo existe para comprobar el fallo.
- Comprobado: con 0,80 los tres pasan; con `-PcoberturaMinimaLineas=0.99` los tres fallan con
  “Rule violated … lines covered ratio is 0.93 / 0.87 / 0.98, but expected minimum is 0.99”.
  No se enlazó a `check`.

## Comandos

```
./gradlew :app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification
cd backend/catalogo-service && ./gradlew test jacocoTestReport jacocoTestCoverageVerification
cd backend/participacion-service && ./gradlew test jacocoTestReport jacocoTestCoverageVerification
# comprobar fallo: añadir -PcoberturaMinimaLineas=0.99
```

Límites: sin verificación visual (sin emulador); la extracción se validó por compilación y pruebas JVM.
El adaptador SAF, `abrirDoi` y `Routes` dependen de Android y siguen sin cubrir en JVM.

Commit sugerido (no realizado): `refactor(cobertura): extrae logica no visual de UI, agrega pruebas y umbral JaCoCo 80%`.
