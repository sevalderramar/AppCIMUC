# Etapa 4.4 — Bibliografía externa · Crossref

## Alcance

Consulta HTTPS pública y fija de metadatos bibliográficos sobre `cross laminated timber`.
Referencias externas sin afiliación ni selección institucional CIM UC. No se descargan
resúmenes/textos completos ni se crean solicitudes. Los cambios de 4.3 se conservan.

Se implementa la propuesta ya autorizada, sin nueva comparación de APIs ni auditoría del MVP.
Contrato y límites previamente consultados en documentación oficial:
[REST API](https://www.crossref.org/documentation/retrieve-metadata/rest-api/) y
[acceso/límites](https://www.crossref.org/documentation/retrieve-metadata/rest-api/access-and-authentication/).
La instrucción del usuario autoriza esta etapa; no se atribuye a material curricular ausente.

## Archivos y flujo

Archivos bajo `app/src/main/java/com/example/appcimuc/`:

| Archivo | Responsabilidad |
|---|---|
| `model/PublicacionExterna.kt` (nuevo) | Metadatos y resultados/errores tipados; enlace HTTPS doi.org |
| `repository/BibliografiaRepository.kt` (nuevo) | API Retrofit, cliente independiente, conversión Gson y control de frecuencia |
| `viewmodel/BibliografiaUiState.kt` (nuevo) | Carga, publicaciones, error, contador y habilitación de reintento |
| `viewmodel/BibliografiaViewModel.kt` (nuevo) | Inicio único, acción manual, StateFlow, estado en memoria de la ruta |
| `ui/BibliografiaScreen.kt` (nuevo) | Avisos, estados, referencias y apertura de DOI con manejo de excepción |
| `ui/ExplorarScreen.kt` (ampliado) | Botón sin reemplazar filtros/controles ni tarjetas existentes |
| `ui/navigation/{Routes,AppNavHost}.kt` (ampliados) | Ruta bibliografia y propietario explícito del VM, conservando rutas de 4.3 |
| `ui/CatalogoLayout.kt` (ampliado) | Aviso opcional para no llamar sintéticas a referencias reales; valor anterior por defecto |

Tres clases nuevas de pruebas en `app/src/test/java/com/example/appcimuc/`:
`repository/BibliografiaRepositoryTest.kt`, `viewmodel/BibliografiaViewModelTest.kt` y
`ui/BibliografiaEnlaceTest.kt`. README y DevLog ampliados, sin reemplazar historial.

Flujo para defensa: botón en Explorar → VM ligado a la entrada Navigation → repositorio
compartido por proceso → HTTPS → Gson/validación → StateFlow → Compose. `LaunchedEffect(vm)`
solo llama un inicio protegido; recomposición/rotación no vuelven a consultar. Salir definitivamente
de la ruta y entrar de nuevo crea otro VM, pero no evade el control compartido de frecuencia.
Resultados y temporizador no se persisten; no se promete recuperación tras muerte de proceso.

## Petición, conversión y límites

```text
GET https://api.crossref.org/works
query.title=cross laminated timber
rows=5
select=DOI,title,published
```

- HTTPS, sin API key ni datos personales. User-Agent académico identificable; se usa acceso
  público, no el pool polite, que requeriría proporcionar correo real. Sin correo inventado.
- Solo título, fecha publicada y DOI; no se solicitan resúmenes ni textos completos.
- `status=ok`, `message-type=work-list`, objeto `message` y array `items` requeridos.
  `items: []` es vacío válido; ausencia de items, JSON inválido o tipos incorrectos son error.
- Título/año/DOI ausentes o nulos no derriban la pantalla. Título sin texto: «Título no disponible»;
  año ausente/fuera de rango: «Año no disponible»; DOI sin formato válido: no ofrece enlace.
  Se muestran máximo cinco elementos, aunque un proveedor responda más.
- No se utiliza una URL arbitraria devuelta por el servidor. Se valida DOI y se construye un
  enlace `https://doi.org/` codificando caracteres de ruta. `ACTION_VIEW` con BROWSABLE;
  captura ActivityNotFoundException/SecurityException y muestra aviso, sin resolver paquetes
  previamente ni añadir permisos/queries al manifiesto.
- Public queries: 1/s, una simultánea. Mutex compartido, sin espera de una consulta en cola;
  además, intervalo mínimo de un segundo **después de terminar** la petición anterior.
- `Retry-After`: segundos o fecha HTTP; cuando existe `Date` se usa como referencia para no
  adelantar por desfase del reloj local. Se aplica también a otros códigos HTTP. 429 sin
  encabezado válido: espera prudente de 60 s. Cálculo saturado para evitar desbordamiento.
- UI muestra segundos y fecha/hora estimada; el reloj monotónico controla el bloqueo real.
  Al terminar el contador solo se habilita el botón: **no se genera ningún HTTP automático**.
  Sin reenvío por cliente, redirecciones HTTP de API ni reconexión automática.
- Cliente Crossref separado del cliente local de Participación. Sin cambios a versiones,
  Gradle, dependencias, manifiestos, backend, solicitudes, contacto ni SAF.

## Compilación y pruebas afectadas

Desde raíz:

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest `
  --tests "com.example.appcimuc.repository.BibliografiaRepositoryTest" `
  --tests "com.example.appcimuc.viewmodel.BibliografiaViewModelTest" `
  --tests "com.example.appcimuc.ui.BibliografiaEnlaceTest" --console=plain
```

Última ejecución: **BUILD SUCCESSFUL**, 15 s; 53 tareas, 15 ejecutadas/38 al día.
Lint: **0 errores / 9 advertencias existentes** (versiones, icono y logo conservado).
21 tests, cero fallos/errores/omitidos; resumen en `pruebas.json`, XML originales bajo
`app/build/test-results/testDebugUnitTest/` (build ignorado). Hubo dos ejecuciones de desarrollo
anteriores correctas (19 s y 17 s); no se atribuyen a pruebas previas del proyecto.

| Suite | Casos | Tipo de evidencia |
|---|---:|---|
| Repositorio | 13 | MockWebServer y API doble: petición exacta, opcionales, vacío/malformados, máximo cinco, URL segura, frecuencia/concurrencia, 429, Retry-After numérico/fecha/desfase/overflow, 503 y timeout sin reenvío |
| ViewModel | 5 | Repositorio/reloj/scope de prueba: carga pendiente, inicio único, estados, bloqueo y cuenta regresiva, recuperación solo manual |
| Apertura | 3 | Lanzador doble: éxito, ActivityNotFoundException y SecurityException; no prueba navegador real |

Solo se ejecutaron las clases nuevas pertinentes; no se repitieron CRUD, pruebas backend,
auditorías, SAF, buscador ni la comparación de APIs. **No se midió ni se acredita cobertura 80%.**

APK `app/build/outputs/apk/debug/app-debug.apk`, SHA-256:
`9673B2688CA568F6CABEC666981EC6B7CE2CA292EBBBE2BEF6BA2DA92D51F7AA`.
`adb -s emulator-5554 install -r ...`: **Success**, sin borrar datos ni desinstalar.
Durante la transición de actualización Android presentó PackageUpdateActivity; el helper
rechazó actuar fuera de AppCIMUC y se continuó al estabilizar, sin interacción con ese diálogo.

## Consulta real Android

Se reutilizó el emulador existente `emulator-5554`. No se arrancaron/reiniciaron servicios o
bases locales y no se escribieron solicitudes. Interacción guiada por ADB sobre UI, no ensayo
humano independiente. Sin endpoint sustituido ni respuestas sintéticas en la aplicación.

| Evidencia | Observación |
|---|---|
| `01-acceso-explorar.xml/.png` | Botón Crossref junto a controles existentes; categoría/año anteriores conservados |
| `02-consultando.png` | Captura demasiado temprana: aún muestra Explorar. **No acredita carga**, se conserva con su nombre |
| `03-primer-resultado.xml/.png`, `04-resultados-finales.xml/.png` | Cinco referencias reales, título/año/fuente/DOI; dos carecen de año. DOI reunidos en `doi-observados.json` |
| `05-apertura-doi.xml/.png`, `doi-intent.txt` | Primer «Abrir DOI» lanzó Chrome; asistente de primer uso, no página editorial |
| `06-rotacion-sin-red.xml/.png` | Tras deshabilitar wifi/datos y rotar horizontalmente, permanecen resultados, sin pantalla de carga/error |
| `07-consulta-sin-red.png` | Transición de navegación con error y espera inicial; no es una captura de carga válida |
| `08-error-desconexion.xml/.png` | Nueva entrada sin wifi/datos: error de conexión y reintento manual |
| `09-red-restaurada-sin-reintento.xml/.png` | Red restaurada; persiste el error, no aparecen resultados automáticamente |
| `10-carga-reintento.png` | Tras pulsar Reintentar, **Consultando Crossref…**, sin resultados ni éxito prematuro |
| `11-resultados-tras-reintento.xml/.png` | Resultado real posterior al reintento, mismos primeros metadatos |

Primer resultado observado: **Cross Laminated Timber**, **2021**,
**10.4324/9781003108597**. Las cinco referencias no son seleccionadas por CIM UC ni se
incorporan a sus proyectos. Se conservan las cadenas de título recibidas, incluso el carácter
de sustitución observado en dos entradas; no se inventaron correcciones bibliográficas.
La ruta de éxito del repositorio exige 200 y una envoltura válida, probada con dobles; no se
realizó captura de paquetes HTTPS ni se atribuye ese estado a un log HTTP nativo inexistente.

### Apertura de DOI: resultado parcial explícito

El lanzamiento desde AppCIMUC aparece en ActivityTaskManager con ACTION_VIEW/BROWSABLE,
`dat=https://doi.org/...`, Chrome y resultado de lanzamiento 0. Android oculta el sufijo en
ese log; el DOI completo está en la UI y su construcción se prueba en JVM. Chrome presentó
FirstRunActivity. **No se aceptaron condiciones, ni se inició sesión ni se cambiaron preferencias**.
Se volvió con Atrás a la aplicación. La llegada a la página editorial del DOI queda pendiente
de un navegador configurado por el usuario, no se declara éxito de navegación remota.

### Desconexión, rotación y restauración

Para desconectar se usaron `adb shell svc wifi disable` y `svc data disable`, siempre con
restauración en `finally` mediante enable. Después de volver desde resultados a Explorar,
una nueva entrada Crossref falló realmente sin conectividad. Tras restaurar la red se capturó
otra vez el error sin tocar Reintentar; solo la pulsación posterior produjo carga/resultado.

Rotación temporal: se guardaron `accelerometer_rotation`/`user_rotation`, se fijó horizontal
sin wifi/datos y luego se restauraron. El primer helper encontró foco null durante la transición:
restauró en finally y se repitió acotadamente con estabilización de UI, no se atribuye a defecto
de AppCIMUC. `rotacion-original.json` y `rotacion-final.json`: auto **1**, rotación **0**.
`red-original.json` y `red-final.json`: avión **0**, wifi **1**, datos **1**. No se alteró fuente,
resolución, latencia del emulador, firewall ni configuración del navegador.

## Pendientes y cierre

- Completar el DOI hasta la página editorial en navegador preparado por el usuario.
- Vacío, JSON malformado, 429/Retry-After, 503, timeout y ausencia de aplicación se comprobaron
  con **dobles JVM**, no forzando límites de Crossref real ni desinstalando aplicaciones.
- No hay persistencia ni prueba de proceso muerto durante consulta; rotación sí observada.
  No se ejecutaron matriz visual completa, accesibilidad humana o fuente ampliada.
- **Cobertura del 80% no medida/no acreditada**. Los 21 casos no equivalen a porcentaje.
- Diff revisado sin eliminación/renombre de archivos ni eliminaciones inesperadas. Parámetros
  opcionales conservan comportamiento previo. `git diff --check` sin errores (avisos LF→CRLF).
- README y DevLog acumulativos. DevLog sigue ignorado por Git y actualizado solo localmente,
  sin forzar inclusión. Cambios previos 4.3 conservados. Sin commits ni push.

Commit sugerido, no realizado:
`feat(android): integra bibliografia externa Crossref con reintento manual`.
