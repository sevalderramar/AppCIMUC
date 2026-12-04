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

---

# Etapa 4.6 — Commits y verificación del refactor en emulador (2026-11-29)

## Commits

Al iniciar, `git status` estaba **limpio**: todo el trabajo de 4.5 ya existía en un único commit
`ab30cd13b8564c1e0003696b08d53ed29ce406e7` (`refactor(cobertura): …`, autor del repositorio, 22:36),
y `origin/main` ya apuntaba a él (**publicado**). Dividirlo en los tres commits pedidos
(`build(cobertura)`, `refactor(android)`, `test(cobertura)`) exige reescribir historia publicada y
force push, prohibido por AGENTS.md. **No se creó, reescribió ni publicó ningún commit.** Decisión pendiente del usuario.

## Verificación en emulador (solo los cuatro flujos del refactor)

Entorno: `emulator-5554`, Android 17, 1080×2400, ya en ejecución. APK debug del commit `ab30cd1`
(SHA-256 `f163d03bdd05e8f1188eb61781d51ae62d9bcb564dde33cd95001cd96543ef5f`), `adb install -r` sin borrar datos.
Interacción por ADB/uiautomator (no prueba humana). Evidencias: `docs/validacion/refactor-4.6-20261129/`.
Las evidencias previas (`bibliografia-externa-20261129`, `respaldo`, `postulacion-remota-20261129`) corresponden
al código anterior al refactor; solo se reutilizó su método (corte de red con `svc`, archivos sintéticos).

| Flujo | Resultado | Evidencia |
|---|---|---|
| Hojas de participación: campos | **Pasó** | Postulación: 4 campos en orden; aporte: 5 campos, Fuente “(opcional)” (`01`, `04`) |
| Foco al primer error (orden visual) | **Pasó** | Postulación solo con nombre → foco en EditText bajo “Correo” (y=1188 vs etiqueta 1128); aporte con nombre+correo → foco bajo “Asunto” (y=834 vs 774) y teclado visible (`02`, `05`) |
| Texto del botón | **Pasó** | “Enviar solicitud”, “Enviar información”; tras fallo de conexión “Reintentar solicitud” (`03`) |
| SAF PDF/imagen: elegir, reemplazar, quitar, rotar | **Pasó** | PDF elegido muestra nombre + “Quitar respaldo”; se conserva tras horizontal→vertical; PNG reemplaza; quitar vuelve a “Seleccionar respaldo” (`06`–`09`) |
| `abrirDoi` | **Pasó** | logcat: `VIEW` + `BROWSABLE`, `dat=https://doi.org/...`, desde `com.example.appcimuc` hacia Chrome (`doi-intent.txt`, `12`) |
| Errores Crossref: CONEXION | **Pasó** | Sin red: “Sin conexión o tiempo de espera agotado. No se reintentará automáticamente.”; sin reintento automático al restaurar red; reintento manual carga resultados (`10`, `11`) |
| Errores Crossref: HTTP, LIMITE, RESPUESTA_INVALIDA, ESPERA | **No verificado en emulador** | Requieren manipular el servicio externo; cubiertos por `BibliografiaTextosTest` |
| SAF: error de lectura / “sin app” al abrir DOI | **No verificado en emulador** | DocumentsUI filtra MIME; no se deshabilitó Chrome. Cubiertos por pruebas JVM |

Ningún flujo falló; no hubo correcciones.

**Cuidado de datos:** los backends locales del usuario estaban activos (8081/8082). El envío de postulación se hizo
con wifi/datos del emulador desactivados; `GET /api/v1/solicitudes?proyectoId=proy-energia` dio `totalElements` 0
antes, después y al final (`solicitudes-*.txt`). El aporte no se envió (se cerró la hoja).

**Restauración/limpieza:** red restaurada a airplane 0 / wifi 1 / datos 1 (estado original); rotación a
`accelerometer_rotation=1`, `user_rotation=0` (original); eliminado `/sdcard/ui.xml` creado por la sesión.
Archivos sintéticos de etapa 3 en Download reutilizados y conservados (no creados aquí). Chrome quedó en su pantalla
de primer uso sin interacción. Volcados XML eliminados por poder no coincidir con la captura; se conservan PNG y textos.

## Pendientes

- Decidir sobre los commits: mantener `ab30cd1` tal cual (recomendado) o autorizar explícitamente reescritura + force push.
- Comprobación manual del usuario sobre los mismos flujos.
- Este anexo de ESTADO.md y la carpeta de evidencias quedan **sin commitear**.

---

# Etapa 4.7 — APK release, fase 1: firma sin secretos (2026-11-29)

## Aplicado — commit `10a13e1` `build(release): configura firma sin secretos` (sin push)

- `app/build.gradle.kts`: lee `storeFile`, `storePassword`, `keyAlias`, `keyPassword` desde
  `keystore.properties` en la raíz (ignorado) o variables `APPCIMUC_STORE_FILE`, `APPCIMUC_STORE_PASSWORD`,
  `APPCIMUC_KEY_ALIAS`, `APPCIMUC_KEY_PASSWORD`. El `signingConfig` release solo se crea con datos completos.
  Tarea `verificarFirmaRelease` (dependencia de `preReleaseBuild`) falla si faltan datos o el archivo no existe;
  sus mensajes no muestran valores.
- `keystore.properties.example`: plantilla sin valores reales (versionada).
- `.gitignore`: `*.jks`, `*.keystore`, `keystore.properties`, con excepción `!keystore.properties.example`.
- Sin dependencias nuevas; URL release, minify, red y permisos **sin cambios**.

## Comprobado

- `git check-ignore`: `keystore.properties`, `*.jks`, `*.keystore` ignorados; `.example` no.
  Ningún keystore ni `keystore.properties` versionado ni presente; variables `APPCIMUC_*` no definidas.
- `:app:assembleDebug` → éxito. `:app:testDebugUnitTest` → éxito.
- `:app:assembleRelease` sin credenciales → BUILD FAILED en `:app:verificarFirmaRelease` con
  «Firma release no configurada: faltan storeFile, storePassword, keyAlias, keyPassword…».
- **No comprobado:** release firmado con keystore real (lo genera el usuario; no se creó ninguno).

## Estado actual del release (sin modificar)

- `PARTICIPACION_BASE_URL` release = `""`: los repositorios de solicitudes devuelven fallo controlado
  sin llamar a red (`baseUrl.isBlank()`); Crossref usa su URL HTTPS fija.
- `isMinifyEnabled` no se declara (falso por defecto); `proguard-rules.pro` existe sin uso; sin `shrinkResources`.
- Cleartext: `main` no declara `networkSecurityConfig` ni `usesCleartextTraffic`; con targetSdk 35 el
  HTTP en claro está bloqueado en release. Solo `src/debug` añade `red_local_debug.xml` (claro solo a `10.0.2.2`/`127.0.0.1`).
- Permisos: solo `INTERNET`. `allowBackup="true"` en `main`.

## Pendiente (fase 2, requiere decisión)

- Usuario: generar keystore fuera del repo, crear `keystore.properties` y construir `assembleRelease`.
- Definir URL HTTPS real del backend para release, minify/reglas R8 y revisar `allowBackup`.

---

# Etapa 4.7 — APK release, fase 2: evaluación en emulador (2026-11-29, completada)

Entorno de evaluación: **emulador**, backends en la PC vistos como `10.0.2.2`.

## Aplicado — commit `bf5a8a6` `build(release): URL y red local para evaluar en emulador` (sin push)

- `app/build.gradle.kts`: propiedad `participacionReleaseUrl`, validada como `participacionBaseUrl` pero
  **solo host `10.0.2.2`** (http/https, sin credenciales/query/fragmento, termina en `/`). Sin valor por defecto:
  si falta queda `""` y las solicitudes fallan de forma controlada sin red.
- `app/src/release/AndroidManifest.xml` + `res/xml/red_release_emulador.xml`: texto plano solo hacia `10.0.2.2`;
  todo lo demás bloqueado. Debug sin cambios.

## Comprobado

- Validación rechaza `http://192.168.1.5:8082/`, `http://u:p@10.0.2.2:8082/` y `http://10.0.2.2:8082` (sin `/`).
- `:app:assembleDebug` y `:app:testDebugUnitTest` → éxito; debug conserva `http://10.0.2.2:8082/` y su propio
  `networkSecurityConfig`.

## Bloqueos resueltos (historial)

- `:app:assembleRelease -PparticipacionReleaseUrl=http://10.0.2.2:8082/` → falla en `verificarFirmaRelease`:
  «faltan storePassword». `keystore.properties` existe pero esa clave falta o está vacía. No se leyó ni modificó
  el archivo. Con PKCS12, `storePassword` y `keyPassword` son la misma contraseña.
- Por lo anterior **no verificados**: APK release, firma (`apksigner`), SHA-256/huella, revisión de secretos en
  APK/BuildConfig/logs, instalación y pruebas en emulador.
- Plan de instalación: Pixel_8 (`emulator-5554`) tiene la app **debug** (otra firma); instalar release ahí exigiría
  desinstalar y borrar sus datos. Se usará el AVD **Pixel_10a** con `-no-snapshot-save`, sin tocar Pixel_8.

- Reintento tras completar `storePassword`: falla en `verificarFirmaRelease` con «no existe el archivo indicado
  en storeFile». El keystore sí existe en `%USERPROFILE%\.android-keys\appcimuc-release.jks` (solo se comprobó su
  existencia). Causa probable, no confirmada (no se leyó `keystore.properties`): rutas Windows con `\` en
  `.properties` se interpretan como escapes; usar `/` (`C:/Users/.../appcimuc-release.jks`) o `\\`.
- Resuelto por el usuario (ruta con `/`). `keystore.properties`, contraseñas y `.jks` no se leyeron ni imprimieron.

## APK release generada y verificada

```
./gradlew :app:assembleRelease -PparticipacionReleaseUrl=http://10.0.2.2:8082/
build-tools/36.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

- Ruta: `app/build/outputs/apk/release/app-release.apk` (9 765 905 bytes; generada, no versionada).
- APK SHA-256: `3446bbb77edcac5854a46b1c229510cf19cf7003726d54b7a2bdc5b23adfd9e0`.
- `apksigner`: **Verifies**, 1 firmante, esquema v2 (v1 no necesario: minSdk 24).
  Certificado SHA-256: `68d065303cab3bbfdba5771bed728f56d305ee632233d7811513c1eaf904ee5a`;
  clave pública SHA-256: `e5d026cb436f9a255acf52881b9711c2d5bf03c894f7724d3b3a7ec2613970b8`.
- Manifiesto: no `debuggable`, solo permiso `INTERNET` (+ permiso interno de AndroidX), `networkSecurityConfig` =
  `red_release_emulador` (base sin texto plano; dominio `10.0.2.2` con texto plano, sin subdominios).

## Revisión de secretos

- `BuildConfig` release: `DEBUG=false`, `APPLICATION_ID`, `BUILD_TYPE`, `VERSION_*`, `PARTICIPACION_BASE_URL="http://10.0.2.2:8082/"`.
- APK: sin `.jks`/`.keystore`/`keystore.properties`/`.env` (único `.properties`: metadatos AGP). 0 coincidencias de
  `storePassword`, `keyPassword`, `APPCIMUC_`, `keystore.properties`, `android-keys`, `appcimuc-release.jks`.
- Log de Gradle: 0 coincidencias de `password`, `android-keys`, `.jks`.
- Logcat del emulador: 0 `FATAL EXCEPTION`; coincidencias de `password`/`APPCIMUC_`/correo sintético solo del teclado
  del sistema y de `adbd` (comandos de prueba), **ninguna del proceso de la app**; la app no registra HTTP.
- Límite: no se comparó contra los valores reales de las contraseñas (no se leyeron, por instrucción).

## Pruebas en emulador (Pixel_10a, Android 17, `-no-snapshot-save`; Pixel_8 sin tocar)

Pixel_10a tenía la app debug (29-oct). Con autorización del usuario: se desinstaló, se instaló la release y al final
se reinstaló la **debug actual**. Evidencias: `docs/validacion/release-4.7-20261129/`.

| Prueba | Resultado | Evidencia |
|---|---|---|
| Abrir app release | **Pasó** | `am start -W` Status ok, 622 ms (`01`) |
| Listar proyectos | **Pasó** | Explorar: «3 resultados», los tres títulos (`02`) |
| Enviar solicitud con backends activos y verificar registro | **Pasó** | «Solicitud registrada…», `Registro: e3e0f941-…`; `GET /api/v1/solicitudes/{id}` devuelve los datos sintéticos enviados, `PENDIENTE`, versión 0 (`03`, `registro-get.json`) |
| Fallo controlado sin backend | **Pasó** | Red del emulador cortada (backends del usuario no se detuvieron): «Sin conexión o tiempo de espera agotado…», app viva (mismo PID), 0 registros (`04`) |

**Limpieza:** la solicitud creada se canceló (`PATCH` 200) y eliminó (`DELETE` 204; el primer `DELETE` sobre
`PENDIENTE` dio 409 por regla de negocio); `GET` posterior 404 y total de `proy-energia` = 0 (`limpieza.txt`).
Red restaurada (airplane 0 / wifi 1 / datos 1), `/sdcard/ui.xml` eliminado, Pixel_10a cerrado sin guardar snapshot.

## Límites

- La APK release solo funciona con los backends activos en la PC y en emulador (`10.0.2.2`); no sirve en un
  teléfono físico ni fuera de esa red.
- No se probó el bloqueo de texto plano hacia otros hosts en tiempo de ejecución (solo se verificó la configuración compilada).
- Sin minify/R8; `allowBackup="true"` sin cambios.

---

# Retiro autorizado de bibliografía externa — 2026-11-30

El usuario autorizó retirar la funcionalidad completa, no solo ocultar el acceso.
Se eliminaron siete archivos de producción y cinco clases de pruebas exclusivos de
Crossref/DOI; se quitaron acceso, ruta y exclusión JaCoCo de la pantalla eliminada.
No se cambiaron dependencias, versiones ni el umbral de 80%.

Las métricas y los 94 tests Android de 4.5 quedan como **históricos anteriores al retiro**,
no como medición de las fuentes actuales. No se recalculó cobertura ni se reejecutaron suites
ya acreditadas. Se compiló producción release/debug y el código de pruebas restante, sin
ejecutarlo. El bloqueo personal de Chrome no se transforma en aprobado: el DOI deja de
pertenecer al alcance nuevo. Evidencias previas conservadas.

Detalle, nueva APK y verificación acotada:
[`../cierre-release/Retiro-bibliografia.md`](../cierre-release/Retiro-bibliografia.md).

---

# Verificación actual posterior al retiro — 2026-11-30

Ejecución explícita autorizada de todas las suites unitarias restantes, reportes y umbrales.
Los apartados anteriores quedan como resultados históricos de cada etapa; no se borran.

| Módulo | Suites / pruebas | Fallos / errores / omitidas | LINE | BRANCH | Umbral LINE 0,80 |
|---|---|---|---|---|---|
| Android (alcance lógico JVM debug) | 10 / 69 | 0 / 0 / 0 | 802/857 = **93,58%** | 577/753 = **76,63%** | Pasó |
| Catálogo | 3 / 13 | 0 / 0 / 0 | 27/31 = **87,10%** | 6/6 = **100,00%** | Pasó |
| Participación | 4 / 56 | 0 / 0 / 0 | 133/135 = **98,52%** | 56/74 = **75,68%** | Pasó |
| **Total** | **17 / 138** | **0 / 0 / 0** | **962/1023 = 94,04%** | **639/833 = 76,71%** | **3/3 pasan** |

Comandos: raíz `:app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification`;
cada backend `test jacocoTestReport jacocoTestCoverageVerification`, con su wrapper y
`--rerun-tasks --offline --console=plain`. BUILD SUCCESSFUL: Android 26 s, Catálogo 41 s,
Participación 46 s; todas las tareas de pruebas/reportes/umbrales ejecutadas, no UP-TO-DATE.

JaCoCo 0.8.13 y exclusiones actuales sin cambios nuevos, sin umbral de ramas.
No se ejecutaron `postgresTest`/`localFlowTest`; CRUD manual no entra en JaCoCo.
Android tenía 94 pruebas antes del retiro; las 25 retiradas eran exclusivas de Crossref/DOI.
No se presenta la comparación de porcentajes como si el universo de código fuera idéntico.

Reportes originales en las rutas anteriores; copias XML, resumen JSON, logs y JUnit en
`../cierre-release/postretiro-*`. Firma/hash y CRUD completo acreditados sobre release
`f0f0c1d…` en [Postretiro-verificacion.md](../cierre-release/Postretiro-verificacion.md).
**API externa mediante Retrofit: pendiente tras retirar Crossref. El backend propio NO es
sustituto.** Sin nuevas APIs, funciones, cambios de versiones, commits ni push.


## Actualización 2026-12-03 — Wikipedia en español (commit 09a45ba)

Medido: 86 tests sin fallos; cobertura de líneas de `:app` 93,93 % (929/989), umbral 80 % verificado. APK release final (`-PparticipacionReleaseUrl=http://10.0.2.2:8082/`) desde 09a45ba, SHA-256 `073C7E364226F12311BBAC2A93DFAB762E4A50F7F1D253BC1A2329935B2EBE8C`, firma v2 verificada. Probado en emulador con backends: Wikipedia en español y CRUD completo. Ver [informe](../apk-final-20261203/Informe.md).
