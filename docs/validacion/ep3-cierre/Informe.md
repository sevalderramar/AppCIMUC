# Cierre técnico EP3 — comprobaciones acotadas (2026-11-29)

## Actualización — prueba manual comunicada por el usuario

El usuario confirma que probó **ambos modales en horizontal, con fuente al 150% y teclado
completo visible**: pudo acceder al último campo, desplazarse, enviar y cerrar sin problemas.
El pendiente de ese recorrido queda **resuelto por prueba manual comunicada por el usuario**,
no por ejecución ni observación directa del agente. No se repitieron pruebas ni se añadieron
capturas o registros de dispositivo para esta comunicación.

Los resultados parciales del agente y sus evidencias se conservan íntegros a continuación
como registro anterior; sus referencias al pendiente táctil describen el estado previo a esta
confirmación. Los errores excepcionales del proveedor SAF siguen comprobados **solo con dobles**,
sin reproducción en proveedor real. No se declaran esos casos ejecutados en dispositivo ni
cobertura del 80%; tampoco se declara EP3 al 100%.

---

## Registro anterior del agente (conservado)

**EP3 no se declara al 100%.** Hay un defecto de posición reproducido y corregido,
pruebas nuevas del lector y un recorrido táctil parcial. Sigue pendiente acreditar ambos
modales con las teclas del IME realmente visibles en horizontal/150%.
No se investigó el buscador ni se repitió la matriz histórica. Todo el contenido introducido fue ficticio.

## 1. Posición tras muerte de proceso: evidencia y corrección

La evidencia histórica permanece intacta: `mvp11-emulador-20261129/Informe.md`, sección
«Restauración tras muerte de proceso». Se leyeron solo los dos XML correspondientes:
no solo la tarjeta, también buscador, chips, contador y controles estaban 160 px más abajo.
Eso por sí solo no demostraba un defecto del Saver ni una causa concreta.

### Reproducción nueva, antes del ajuste

Emulador `emulator-5554`, Android 17, vertical, fuente 1.0, ventana 1080×2400;
Proyectos, Materiales/2026, un resultado `proy-mezclas`, Recordar apagado, IME oculto.
Se omitió la consulta para no usar entrada automatizada del buscador: **no es una repetición
idéntica del texto histórico**, sí del mismo listado y diferencia de posición.

Se añadió temporalmente telemetría `EP3Pos` en ExplorarScreen: índice/offset de LazyGridState,
viewport, ventana/densidad/fuente, IME, claves/índices/offsets/tamaños de elementos visibles.
No registró texto de consultas ni formularios. Se retiró completamente al terminar la medición.

| Medida | Antes de HOME/kill | Restaurado sin ajuste | Restaurado con ajuste |
|---|---|---|---|
| PID | 23435 | 23763 | 23923 → 24129 en control corregido |
| Índice / offset estable | 0 / 281 | 0 / 121 | 0 / 281 → 0 / 281 |
| Viewport estable | 996×1662 | 996×1662 | 996×1662 en ambos |
| Primer viewport al restaurar | — | **996×1872** | **996×1662** |
| Encabezado / tarjeta, altura estable | 1342 / 559 px | 1342 / 559 px | 1342 / 559 px |
| Encabezado durante carga de preferencia | — | 1392 px | 1392 px, sin recortar offset |
| Tarjeta relativa al grid estable | y=1103 | y=1263 | y=1103 en ambos |
| Título visible absoluto | y=1689 | y=1849 | y=1689 en ambos |
| IME / fuente / ventana DP | 0 / 1.0 / 411×914 | iguales | iguales |

Evidencia: `posicion-antes.txt`, `posicion-despues.txt`, `proceso-antes.xml`,
`proceso-despues.xml`, `corregido-antes.txt/.xml` y `corregido-despues.txt/.xml`.

**Causa localizada:** `currentBackStackEntryAsState` publica inicialmente una entrada nula.
El Scaffold omitía la barra inferior durante ese primer layout de restauración: el viewport
aumentaba 210 px (80 dp). Con encabezado transitorio de 1392, espaciado 42 y tarjeta 559,
el máximo de scroll de ese frame era `1392+42+559-1872 = 121` px: recortaba el offset
281 antes de volver al viewport normal. Tras estabilizarse el contenido quedaba la diferencia
de **160 px**, con el mismo índice y sin teclado. No era solo una coordenada de captura.

**Cambio mínimo:** en `ui/navigation/AppNavHost.kt`, reservar la barra principal también
cuando `currentRoute == null`. Con ruta resuelta se conservan las condiciones anteriores:
Inicio/Explorar tienen barra; detalle/formularios no. No se guarda una posición duplicada,
no se alteran filtros, consultas, SavedStateHandle, DataStore ni la navegación.

Procedimiento en las tres comprobaciones: HOME, esperar 3 s, `am kill com.example.appcimuc`
solo en segundo plano, PID ausente, Recientes y pulsar la misma tarjeta de tarea #17.
Se conservó la tarea, sin force-stop, CLEAR_TASK, desinstalación ni borrado de datos.

### Control final sin telemetría

APK final instalada con `adb install -r`, PID **24247 → 26557** tras muerte de proceso.
`final-antes.xml`, `final-despues.xml`, `final-comparacion.txt`: **0 diferencias** entre
textos/descripciones y bounds de los nodos correspondientes. No se deducen índices del XML;
los índices se midieron en el control instrumentado anterior. No se generaliza a todos los
tipos, tamaños, estados de foco o dispositivos. La restauración de consultas tiene evidencia
histórica; este control de posición no vuelve a probar la consulta ENSAYOS.

## 2. Ambos modales, horizontal/150%: parcial, no aprobado estricto

Se prepararon antes en vertical/fuente normal los cuatro campos obligatorios ficticios
(Demo, demo@example.test, Demo/Ficticio; en aporte además Referencia). Esa preparación usó
inyección de texto ADB y **no acredita acceso táctil**.

Ya en 2400×1080, `font_scale=1.5`, rotación bloqueada horizontal y visibilidad de IME habilitada,
el tramo evaluado usó exclusivamente **`input touchscreen tap` y `input touchscreen swipe`**:
sin rueda, Tab, teclas físicas, keyevents ni scroll por ejes para alcanzar controles.

| Operación ejecutada | Postulación | Aporte |
|---|---|---|
| Arrastrar hasta último campo y tocarlo | Motivación: foco visible | Fuente: foco visible |
| Arrastrar el cuerpo hasta Enviar | Botón alcanzado | Botón alcanzado, también selector opcional |
| Tocar Enviar con formulario válido | Confirmación simulada observada | Confirmación simulada observada |
| Reabrir, tocar campo y cerrar por X | Cerrado, sin modal después | Cerrado, sin modal después |

Pero `mInputShown=true` y `mIsInputViewShown=true` **no bastaron**: las capturas inspeccionadas
`postulacion-ime-abierto.png` y `aporte-ime.png` muestran únicamente una barra flotante de Gboard,
sin teclas. InputMethod declaró `mGivenContentInsets=[0,1006][0,0]`, sin un área inferior ocupada
por teclado. Se hizo un reintento acotado de visibilidad/enfoque, sin resolverlo, y se detuvo.
No se infiere que la app o el formulario impidan el recorrido con un teclado completo.

`postulacion-enviar.xml`, `aporte-enviar.xml` y `*-estado-ime.txt` documentan ese estado parcial.
`postulacion-ime.png` es el primer intento, anterior al foco efectivo: no acredita IME abierto.
**Pendiente:** repetir con Gboard mostrando teclas reales, no aprobarlo por el flag del sistema.

### Pasos manuales concretos para cerrar el pendiente

1. En emulador o equipo de pruebas, anotar ajustes, poner fuente 150% y horizontal.
   Habilitar el teclado en pantalla con teclado físico conectado si corresponde.
2. Abrir cada modal y completar datos ficticios válidos. Solo con dedo/mouse-drag equivalente,
   alcanzar Motivación (postulación) o Fuente (aporte), tocar el interior y comprobar visualmente
   que hay **teclas** y cursor. Si solo aparece la barra flotante, detener y no marcar aprobado.
3. Tocar una tecla visible. Manteniendo el teclado abierto, arrastrar el cuerpo (no rueda/Tab)
   hasta Enviar; tocarlo y comprobar confirmación simulada. Registrar un vídeo breve del tramo.
4. Reabrir, enfocar último campo con teclas visibles y tocar X. Comprobar cierre. Repetir en el
   otro modal, sin sustituir estos pasos por un harness o un salto de foco.
5. Restaurar y releer los ajustes originales. En esta sesión quedaron restaurados
   fuente=1.0, rotación=0, auto=1, show_ime_with_hard_keyboard=0 (`ajustes-restaurados.txt`).

## 3. Transición de ModalBottomSheet

Se conserva la implementación existente: `rememberModalBottomSheetState(skipPartiallyExpanded=true)`,
ancho máximo 640 dp y scrim negro al 50%. Fuentes oficiales de **Material3 Android 1.3.1**
consultadas sin cambiar dependencias (sources.jar descargado solo a Temp/opencode):
`ModalBottomSheet.kt`, línea 194 llama `sheetState.show()` desde LaunchedEffect;
el estado parte en Hidden (404), y el scrim usa `animateFloatAsState` (411).
Fuente: `https://dl.google.com/dl/android/maven2/androidx/compose/material3/material3-android/1.3.1/material3-android-1.3.1-sources.jar`.

`apertura-inicio.png` y `apertura-final.png` fueron capturadas alrededor del mismo tap e
inspeccionadas: detalle → hoja con fondo atenuado. No miden duración ni muestran por sí solas
todos los frames intermedios. La animación de entrada proviene de Material3; comunica pasar
del detalle a una **tarea modal temporal**, conservando el proyecto de contexto y bloqueando
su interacción mientras se edita. La confirmación posterior es otro estado, siempre simulado.
No se atribuye a la X una animación de salida que el código no solicita: la X limpia el estado
y retira el composable; el dismiss gestionado por Material3 sí llama a hide.
No se agregaron animaciones decorativas.

## 4. Ramas del lector: pruebas JVM, no fallos reales de proveedor

```powershell
& docs/validacion/ep3-cierre/EjecutarErroresSelector.ps1
```

El ejecutor copia **sin cambios** el cuerpo actual de `leerRespaldoLocal` a un archivo temporal,
lo recompila junto a dobles Kotlin de ContentResolver/URI/Cursor/stream y utiliza el ejecutor
JVM ya existente. No edita el lector de producción ni añade dependencias. SHA-256 del cuerpo:
`13F89A29F4B21E00431B7C5D34F8CB9B5D26437B50BB104F372030130CE24FD9`.

**34 comprobaciones correctas** (`lector-jvm.txt`): nombre null/vacío/blanco, cursor null,
columna ausente, sin filas → fallback «Archivo sin nombre»; nombre normal; stream null,
SecurityException/FileNotFound al abrir; IOException al leer; excepciones de tipo/metadatos;
MIME desconocido/no permitido y URI no-content. Verifica cierre de cursor/stream y lectura
de un solo byte, incluso al fallar. Con VM real comprueba que fallar conserva respaldo/campos
y no agrega errores obligatorios. El callback UI ya captura Exception y conserva cancelación.

**Límite:** esto prueba lógica recompilada con dobles, no un ContentResolver Android real,
no el callback coroutine en dispositivo ni permisos concedidos/revocados. No se provocaron
esos fallos en un proveedor real. Para acreditarlos haría falta un proveedor controlado que
omita DISPLAY_NAME, deniegue acceso y devuelva un stream defectuoso, y verificar mensaje,
conservación de respaldo/campos y posibilidad de seguir/finalizar. Sigue pendiente esa evidencia.

## 5. Verificaciones y cierre

- APK final sin telemetría SHA-256: `7DB6AD3C336E8CB19AB8A84CB85024730D30CDFF05574D7846B8965B86FC4776`.
- `gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest --console=plain`:
  **BUILD SUCCESSFUL**, 12 s, 48 tareas (13 ejecutadas); lint **0 errores / 9 advertencias**.
  UnitTest **NO-SOURCE**, no suite aprobada. El harness nuevo se ejecutó además por separado.
- No existe medición de cobertura en esta tarea: 34 comprobaciones **no equivalen a 80%**.
- Único cambio nuevo de producción: condición inicial de barra en AppNavHost; telemetría retirada,
  ExplorarScreen sin diff. Cambios previos de selección SAF y backend conservados.
- Backend, Docker, dependencias y buscador sin modificar; sin commits/push ni borrados.
- Alcance cerrado hasta donde se pudo comprobar; no sustituye la validación táctil pendiente
  con teclado completo ni las pruebas de proveedor real.
