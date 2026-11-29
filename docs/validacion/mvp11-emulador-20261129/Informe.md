# Etapa 1.1 — entrada de texto y verificaciones pendientes

Ejecución local del **2026-11-29**, aproximadamente 00:13–00:44 UTC−03, sobre el AVD Pixel_8/API37 ya abierto. Fuentes de contraste: AGENTS.md, informe/registro de etapa 1, código y configuración existentes, requisitos transcritos por el usuario. No se leyeron PDF originales de evaluación. Los documentos del equipo/modelo previamente inspeccionados siguen siendo contexto; no se convierten propuestas del equipo en integraciones reales.

## Resumen

- La [matriz ampliada](../../PRUEBAS_MVP.md#etapa-11--aislamiento-y-pendientes-2026-11-29) conserva los resultados anteriores y registra **15 grupos Aprobados por ejecución, 3 Fallidos reproducibles y 2 No ejecutados**. Los 36 ensayos de entrada se agrupan por palabra/método/cadencia; no es una suite ni un porcentaje de cobertura. No sumar estos grupos a casos históricos superpuestos.
- La pérdida no queda limitada al comando `input text`: apareció también con taps automatizados sobre Gboard visible. El pegado completo funcionó en las 12 repeticiones. **Causa raíz C: no determinada**, no diagnóstico por diferencia entre métodos.
- Restauración de catálogo conservando tarea verificada: PID 5865 → ausente → 14012, tarea #19 y ActivityRecord iguales, contexto restaurado.
- Ráfagas: una confirmación visible por flujo y regreso sin destinos extra. En postulación/aporte, taps posteriores fuera del diálogo lo cerraron; no se oculta ese comportamiento.
- Horizontal/150%/IME: edición de último campo, botón Enviar y cierre X comprobados en ambos modales mediante rueda del emulador y taps. No se certifica recorrido exclusivamente táctil.
- Pendientes: teclado físico manual y recorrido extremo solo táctil. No se ha demostrado una corrección concreta ni se ha implementado ninguna.

## Versión y conservación

Rama `main`, HEAD `90f2929ad796b02ea12592bd7c7734d9954880b0`, con las modificaciones previas del usuario y de documentación. APK local `app/build/outputs/apk/debug/app-debug.apk` e instalada, ambas SHA-256:

```text
292531813B20A792864EB1AB5F466777ED714483335522A6C270C139D1A69689
```

Se leyó la ruta `pm path` y se extrajo una copia de base.apk al directorio temporal para comparar el hash. No se recompiló, reinstaló ni actualizó ninguna dependencia. `version.txt`, `git-inicial.txt` y `diff-inicial.patch` identifican el punto de partida; el estado inicial guardado ya incluye esta nueva carpeta creada para documentar, no es trabajo previo del usuario.

La instantánea inicial SHA-256 incluye **297 archivos**: fuentes/configuración seguidos, JPG locales, evidencias de la etapa 1, AGENTS y DevLog. Antes de documentar: cero cambios. Al cierre solo debe diferir `docs/PRUEBAS_MVP.md`, autorizado para ampliar la matriz. No se tocaron las evidencias anteriores ni sus manifiestos. Ver `conservacion.txt` y `git-final.txt`.

No se hizo git add, commit, push, borrado de datos ni desinstalación. No se añadieron funcionalidades, recursos Android, pruebas/dependencias del proyecto ni configuración. Helpers temporales fuera del proyecto; copias textuales de evidencia en `helper-previo-leido.txt` y `helper11-ejecutado.txt`, no código incorporado a producción. README y DevLog permanecen intactos en esta etapa limitada a documentación de validación.

## Métodos de entrada: caracteres frente a reemplazos

### Método previo revisado

`Type-Text` del helper previo (líneas 65–69) ejecuta:

```powershell
adb -s emulator-5554 shell input text ENSAYOS
```

No llama a setText, no pega el portapapeles ni borra/reemplaza el campo por cada letra. Solo sustituye espacios por `%s` antes de pasar el argumento; no influye en ENSAYOS/PROCESOS. El borrado Ctrl+A/DEL se hizo una vez antes de cada intento. `input-help.txt` identifica `text` como entrada de fuente keyboard; no se lo trata como pegado atómico. La ayuda por sí sola no mide cada evento que realmente recibió el IME.

`Type-Slow` ejecuta un `input text` por carácter, en orden, con pausa añadida de 180 ms. No envía prefijos completos sucesivos ni reemplazos de texto completo. No se confunde este método con un teclado físico real.

### Teclas visibles

UIAutomator no expuso los nodos de teclas de Gboard. Se inspeccionaron PNG reales de 1080×2400 y se pulsaron centros de teclas mediante `input tap`; las coordenadas constan en el helper y registro. No se pulsaron sugerencias/autocompletado. Se intentó CapsLock por doble tap Shift; el texto visible normal fue **Ensayos/Procesos**, no todas las mayúsculas. No se cuenta esa diferencia de caso como pérdida de letras ni se oculta: CSV `exacto=false`. No se midió la composición que Gboard entregó a onValueChange.

- Normal: pausa añadida 350 ms después de cada tap, más latencia de ADB.
- Rápida: sin pausa añadida entre comandos; no implica cero latencia ni una velocidad humana medida.
- Tres repeticiones por palabra y cadencia.

### Pegado completo real

Se escribió pausadamente una cadena, verificó exacta y copió la selección con `KEYCODE_COPY` (278). Después se borró y pegó con **KEYCODE_PASTE (279)**. No se usó `input text` como sustituto de pegar.

- Normal: una operación de pegado por intento.
- Rápido: tres reemplazos completos por intento con Ctrl+A entre ellos y pausas solicitadas de 50 ms; el resultado esperado es una palabra, no tres concatenadas.
- Cada palabra/cadencia se repitió tres veces.
- Se preservó fuera de las evidencias el texto previo del portapapeles host y se restauró/verificó al terminar. No se publica ese contenido.

### Teclado físico

No se dispone de una sesión de escritura humana controlada por estas herramientas. No se afirmó ausencia de teclado físico en el computador, ni se etiquetaron eventos ADB como ensayo físico. Queda No ejecutado con instrucciones más abajo.

## Resultados observados de entrada

[entradas.csv](entradas.csv) conserva los 36 intentos individuales con texto objetivo, texto visible, resultado de búsqueda, hora y PNG/XML. Todos se hicieron en Proyectos con Todos/Todos y un solo buscador. Se ocultó el IME para leer el contador sin desplazar el campo durante la escritura.

| Método/cadencia | Objetivo | Visibles en tres repeticiones | Resultados |
|---|---|---|---|
| Gboard visible, 350 ms | ENSAYOS | Ensayos / Ensayos / Ensayos | 1 / 1 / 1 |
| Gboard visible, 350 ms | PROCESOS | Procesos / Procesos / Procesos | 1 / 1 / 1 |
| Gboard visible, sin pausa | ENSAYOS | Esys / Esao / Esys | 0 / 0 / 0 |
| Gboard visible, sin pausa | PROCESOS | Poeo / Pcssr / Poeos | 0 / 0 / 0 |
| ADB por carácter, 180 ms | ENSAYOS | ENSAYOS / ENSAYOS / ENSAYOS | 1 / 1 / 1 |
| ADB por carácter, 180 ms | PROCESOS | PROCESOS / PROCESOS / PROCESOS | 1 / 1 / 1 |
| ADB una cadena en ráfaga | ENSAYOS | ENSAYOS / ENSAYOS / ENSAYOS | 1 / 1 / 1 |
| ADB una cadena en ráfaga | PROCESOS | PROCESOS / PROEOSS / PROCEOS | 1 / 0 / 0 |
| Pegado único | ENSAYOS | ENSAYOS / ENSAYOS / ENSAYOS | 1 / 1 / 1 |
| Pegado único | PROCESOS | PROCESOS / PROCESOS / PROCESOS | 1 / 1 / 1 |
| Tres reemplazos completos rápidos | ENSAYOS | ENSAYOS / ENSAYOS / ENSAYOS | 1 / 1 / 1 |
| Tres reemplazos completos rápidos | PROCESOS | PROCESOS / PROCESOS / PROCESOS | 1 / 1 / 1 |

Hay intermitencia: los tres ENSAYOS rápidos ADB de esta serie fueron correctos, aunque fallaron en la etapa anterior. Los fallos anteriores no se invalidan ni reemplazan. Los resultados de búsqueda se corresponden con los textos alterados observados; no se atribuye por ello un segundo fallo al algoritmo de filtrado.

`03-teclas-primer-intento` es un intento preliminar sin cadencia formal que produjo Esys; no se cuenta entre los 36. Los nombres Gboard rápido/normal en CSV identifican el método, no escritura humana.

## Recorrido estático del texto

Base de rutas: `app/src/main/java/com/example/appcimuc/`.

| Tramo | Archivo/líneas | Inspección, no instrumentación de callbacks |
|---|---|---|
| Valor y evento del campo | `ui/ExplorarScreen.kt:170–183` | OutlinedTextField recibe `value=estado.texto`; onValueChange entrega el **nuevo String completo**, no un carácter delta, a onBuscar. |
| Callback y scroll | `ui/ExplorarScreen.kt:100–109`, `77–81` | Invoca onBuscar con ese String y después solicita scrollToItem(0) en coroutine. No hay concatenación ni borrado manual de caracteres. |
| Conexión al VM | `ui/navigation/AppNavHost.kt:115–124` | collectAsState consume StateFlow y pasa `mainViewModel::buscar` al callback. |
| Buscar por tipo | `viewmodel/MainViewModel.kt:142–149` | Limita a 500 caracteres y copia el valor completo al campo del tipo actual. No hace append, debounce ni petición de red. |
| Estado autoritativo | `viewmodel/MainViewModel.kt:178–183` | Lee handle, transforma, guarda, relee, filtra y asigna `_explorarUiState.value`. Las escrituras del handle y asignación se realizan síncronamente en esta función; el retorno visual depende de Compose/collector. |
| SavedStateHandle | `viewmodel/ExplorarEstadoGuardado.kt:20–44` | Lee/escribe consultas completas y entradas pequeñas. El límite 500 no explica pérdidas en palabras de 7/8 caracteres. |
| Filtrado y valor visible | `viewmodel/ExplorarUiState.kt:27–30`, `46–72` | `texto` selecciona la consulta original; normalizar trim/minúsculas se usa para buscar, no para reemplazar el texto visible. |
| Regreso a UI | `ui/navigation/AppNavHost.kt:116`, `ui/ExplorarScreen.kt:171` | StateFlow → collectAsState → valor String del campo. StateFlow no es un registro de todos los eventos de teclado. |

**Límite importante:** que StateFlow pueda conflar estados intermedios no demuestra por sí solo pérdida del texto final si cada onValueChange entrega el String correcto. No se midieron los argumentos reales de cada onValueChange/buscar en este binario. No se afirma dónde desapareció la primera letra.

## Hechos, hipótesis y conclusión causal

### Hechos

1. La experiencia de entrada de la app mostró pérdida/reordenación de letras en ráfagas automatizadas por dos rutas de entrada incremental.
2. El helper previo no estaba enviando reemplazos completos por letra ni ejecutando un borrado entre cada letra. Las palabras ASCII utilizadas no requieren escape de espacios.
3. Pegados completos y entrada pausada se conservaron en los ensayos descritos, salvo la diferencia de caso de Gboard normal.
4. Los controles de teclado visible también se accionaron mediante ADB; no constituyen una reproducción humana independiente del inyector/emulador.
5. El código inspeccionado maneja Strings completos y no contiene una regla intencional que elimine esas letras. No hay traza runtime del contenido antes/después de cada tramo.

### Hipótesis no confirmadas

- A: retorno del estado de edición al campo/foco/scroll/IME no suficientemente inmediato bajo ráfagas; posible interacción de la ruta String–Flow–recomposición.
- B: temporización, entrega/coalescencia de eventos inyectados, Gboard o API37 antes de onValueChange. Los resultados por métodos diferentes no eliminan esta posibilidad porque comparten ADB/emulador.
- Los cambios de caso observados no se han aislado entre Shift/CapsLock, IME y reinicio de sesión de entrada.

### Conclusión

**C — causa todavía no determinada.** Existe un síntoma reproducible visible en la app bajo las condiciones documentadas; no hay prueba suficiente para atribuir exclusivamente la causa a producción o al helper. No se anuncia una corrección validada. El alcance no se extrapola a otros Android, teclado físico o escritura humana.

## Restauración tras muerte de proceso, con tarea conservada

Se dejó recordar filtros apagado para evitar confundir DataStore con restauración de tarea. Proyectos, consulta ENSAYOS, Materiales/2026, un resultado y posición reconocible.

1. Guardar PNG/XML y PID 5865; tarea #19, ActivityRecord `224564866`.
2. HOME; esperar tres segundos para onStop/snapshot.
3. `adb -s emulator-5554 shell am kill com.example.appcimuc` **en segundo plano**.
4. Verificar `pidof` vacío; comprobar que Recientes mantiene tarea #19 y ActivityRecord.
5. Abrir Recientes y pulsar esa misma tarjeta AppCIMUC, observada por UIAutomator; no lanzar CLEAR_TASK ni force-stop.
6. Esperar arranque; PID 14012, tarea #19 y ActivityRecord conservados. ENSAYOS, chips y resultado coinciden con el antes. La tarjeta sigue visible, pero sus bounds cambian de `[95,1689][518,1748]` a `[95,1849][518,1908]`: **160 px más abajo**. No se acredita restauración exacta de posición; el aprobado se limita a proceso/tarea y valores del contexto.

Evidencia: `proceso.txt`, `proceso-01-contexto-antes.png/.xml`, `proceso-02-recientes.xml`, `proceso-03-contexto-restaurado.png/.xml`, `estados-observados.txt`. Un mCurrentFocus=null transitorio durante el arranque bloqueó la primera captura; se esperó sin nuevos taps. No fue un cierre ni fallo de la app.

No equivale a rotación, ni a la apertura fría sin tarea de la etapa 1. No se probaron en esta muerte de proceso todos los tipos o formularios.

La comparación final de XML detectó el desplazamiento de 160 px y se corrigió la descripción antes de entregar. Es una observación pendiente de repetición/aislamiento (foco, ajuste de scroll, snapshot), no se oculta ni se presenta como un defecto reproducido en múltiples intentos. La conservación exacta de posición requiere una comprobación adicional, manteniendo constantes foco y viewport antes de HOME.

## Pulsaciones repetidas y navegación

En cada flujo se prepararon valores ficticios válidos y se registró la pantalla anterior. Se capturó vídeo Android screenrecord de 14 s antes/durante/después. Ráfagas de cinco taps a la coordenada observada del botón, con pausa solicitada de 35 ms entre comandos; **cada input tap añade latencia no medida**, por lo que no se afirma una separación real exacta de 35 ms ni concurrencia.

| Flujo | Coordenada | Secuencia observada | Regreso |
|---|---|---|---|
| Contacto/resumen | 540,1662 | Resumen → una confirmación simulada estable | Un regreso a proyecto y otro a catálogo, sin destinos adicionales |
| Postulación | 540,2211 | Formulario → un éxito simulado → cierre por taps que ya caen fuera del diálogo | Proyecto → catálogo en un paso |
| Aporte | 540,2211 | Formulario → un éxito simulado → cierre por taps fuera del diálogo | Proyecto → catálogo en un paso |

No se afirma que los cinco taps invocaran cinco callbacks: después de la transición el botón anterior desaparece y cambia el destino del impacto. No se detectaron reaperturas/éxitos repetidos ni destinos duplicados en estas secuencias. La pérdida automática de visibilidad de la confirmación en los dos modales se registra como observación de interacción, no se oculta ni se presenta como confirmación persistente.

Vídeos originales `duplicados-contacto.mp4`, `duplicados-postulacion.mp4`, `duplicados-aporte.mp4`. Las imágenes `*-secuencia-derivada.png` son planchas **derivadas de fotogramas reales**, no capturas UI independientes ni mockups: extracción con VLC ya instalado, decodificación software, escena cada cinco frames codificados. Se inspeccionaron las tres secuencias muestreadas. El muestreo y la UI no permiten contar eventos internos invisibles; el vídeo completo se conserva para revisión. No se añadieron dependencias al proyecto.

Inspección complementaria: `ContactoViewModel.confirmar`/`ParticipacionViewModel.enviar` usan compareAndSet y transiciones que descartan pasos/modal incorrectos; `AppNavHost` conserva un solo destino de contacto y guarda entradas/salidas por ruta. Esto justifica la implementación, no reemplaza la evidencia de ejecución ni es una prueba de concurrencia. No existen solicitudes persistidas ni envíos reales que contar.

`duplicados-06-postulacion-exito` muestra el detalle tras el cierre por taps exteriores, no el diálogo de éxito pese al nombre. La prueba de su aparición está en el vídeo. El intento posterior de buscar Entendido falló porque el diálogo ya estaba cerrado: incidencia del selector, no fallo de producción. No se borró ni renombró esa evidencia.

La prueba histórica que también incluía rotación en el resultado no se recalifica íntegramente: aquí se ensayó la ráfaga y el regreso solicitados en 1.1, no la rotación de cada confirmación.

## Modales horizontal + fuente 150% + IME

Configuración temporal: fuente 1.5, rotación manual horizontal, teclado visible incluso con teclado hardware. Se prepararon datos válidos en vertical solo como setup; al cambiar configuración se reenfocó el campo cuando el IME se había ocultado.

- **Postulación:** editar motivación y añadir texto; con IME abierto, desplazar cuerpo usando `input mouse scroll 1800 320 --axis VSCROLL,-8`; Enviar queda en bounds `[1058,282][1475,355]`, arriba del IME que comienza aproximadamente en y394. Tap real sobre Enviar → éxito simulado. En otra apertura se reenfocó un campo con IME y X cerró la hoja.
- **Aporte:** editar fuente opcional y añadir texto; misma rueda; Enviar en `[1010,282][1522,355]`, arriba de IME. Tap real → éxito simulado. Otra apertura con IME reenfocado se cerró con X.
- El último campo y Enviar no caben completos simultáneamente en ese alto: se probó primero edición y luego desplazamiento, sin ocultar IME antes de pulsar Enviar. No se certifica legibilidad completa del encabezado sin su propio scroll.
- Los swipes táctiles ensayados no completaron el acceso al botón; **no se ha demostrado que sea imposible**. Rueda nativa del emulador + taps sí se ejecutaron. Recorrido exclusivamente táctil: pendiente, sin atribuir defecto al producto.
- TAB desde el campo multilineal insertó `\t`, no movió foco; no se usó como evidencia de accesibilidad al botón. La motivación siguió siendo válida.

Evidencia válida: `ime150-post-04`, `06`, `07`, `10`, `11`; `ime150-aporte-03`, `04`, `05`, `06`, `07` (ver nombres completos en matriz y carpeta). Algunas preparaciones con nombres que incluyen IME no lo muestran realmente: `ime150-post-08-cerrar-con-ime` y `ime150-aporte-01/02` siguieron a cambios de configuración que ocultaron teclado; se conservaron y no acreditan IME. Los reenfoques posteriores sí muestran el teclado en PNG y ventana reducida.

## Ajustes y bloqueos de entorno

Originales y restaurados:

```text
font_scale=1.0
accelerometer_rotation=1
user_rotation=0
show_ime_with_hard_keyboard=0
```

Archivos: `ajustes-originales.txt`, `ajustes-restaurados.txt`, `cierre.txt`. Gboard original no se sustituyó ni reconfiguró; solo se habilitó temporalmente su visibilidad. El texto previo del clipboard host se restauró y la comparación final fue true, sin publicar su contenido. No se tocaron otras aplicaciones de un teléfono personal; todo el control de Android fue sobre emulator-5554.

Bloqueos resueltos: foco null durante restauración (esperar), selector Entendido tras cierre automático (revisar vídeo), `input --help` no válido (la ayuda es `input help`), extracción de frames VLC inicialmente fallida por conversión hardware (se utilizó decodificación software). No son defectos de la app. La falta de una sesión de teclado físico humano y el recorrido solo táctil pendiente no se marcan aprobados.

## Instrucciones concretas para lo pendiente

### Escritura física/manual

1. En Pixel_8 vertical/fuente 1.0, Proyectos y Todos/Todos, enfocar buscador.
2. Con el **teclado físico real** del computador, sin ADB para escribir, Ctrl+A/Borrar; teclear ENSAYOS normalmente y luego rápidamente. Repetir tres veces cada cadencia. Repetir con PROCESOS. No usar autocompletado ni corregir el resultado antes de capturarlo.
3. Anotar palabra pretendida, texto exacto visible, caso, número de resultados y si hubo corrección del IME. Capturar después de ocultar teclado para ver contador.
4. Repetir opcionalmente con clicks humanos en las teclas Gboard visibles, sin el helper. Describir la cadencia, sin inventar pulsaciones/segundo.
5. Ambas palabras completas deben producir un resultado en este catálogo. Si hay pérdidas, conservar intento íntegro y registrar IME/SDK/ajustes; si no, no descartar los fallos automatizados anteriores.

### Horizontal/150%/IME solo táctil

1. Anotar ajustes actuales y activar horizontal, fuente 1.5 y teclado visible.
2. En cada modal, completar un borrador ficticio, reenfocar campo final tras configurar y verificar visualmente teclado abierto.
3. Usando solo arrastre táctil/mouse-down+drag equivalente a dedo, sin rueda ni comandos de scroll por eje, alcanzar último campo, escribir, alcanzar y pulsar Enviar; probar X con IME en otra apertura.
4. Registrar puntos de inicio/fin de gestos, resultado y vídeo. Si no se alcanza, distinguir gesto absorbido por TextField/scroll del cuerpo y no afirmar imposibilidad por un intento.
5. Restaurar/releer los cuatro ajustes originales. No borrar datos ni desinstalar.

## Corrección mínima candidata, no implementada

**No procede afirmar todavía una corrección necesaria en producción.** Primero localizar el primer tramo donde se pierde texto: ensayo humano y, si persiste, inspección de argumentos de onValueChange/buscar con depuración sobre la APK debug, anotando que pausar/loguear puede alterar la temporización. Comparar entrada del callback, handle, último estado emitido y valor recompuesto; no inferirlos solo del PNG.

Si se confirma que el callback recibió la cadena correcta pero el retorno al TextField la revierte por temporización, una candidata acotada sería mantener el estado inmediato de edición en el componente y notificar al VM, sincronizando explícitamente limpiar/cambio de tipo/restauración. **Archivo candidato: `ui/ExplorarScreen.kt`**. No cambiar repositorio, datos, versiones o arquitectura por defecto; tocar MainViewModel/SavedState solo si una traza localiza allí la divergencia. No añadir demoras arbitrarias ni concatenar Strings completos como si fueran deltas.

Criterio de aceptación de una futura corrección: misma secuencia de letras exacta que emite el método controlado, sin pérdidas/reordenación, en ambas palabras y varias repeticiones normales/rápidas/pegadas; separar mayúsculas/autocorrección del IME. Búsquedas correctas, limpiar/tipos/contexto, restauración con tarea y DataStore sin regresión. Los pegados completos deben seguir reemplazando, no concatenando. Si la divergencia se demuestra anterior al callback, corregir el método/entorno y no producción sin fundamento.

Los JPG `ilustracion_reciclaje.jpg` e `ilustracion_procesos.jpg` siguen existiendo y sin seguimiento; el catálogo los referencia y la APK identificada los incluye. No se añadieron a Git: un clon de HEAD sigue sin reproducir esta copia local.

Mensaje de commit sugerido, no ejecutado: `docs: documenta aislamiento de entrada y verificaciones pendientes del MVP`.
