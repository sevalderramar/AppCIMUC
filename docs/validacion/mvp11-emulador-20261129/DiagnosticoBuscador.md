# Diagnóstico acotado del buscador — 2026-11-29

## Realizado

- Repositorio limpio al inicio (`git status --short` y `git diff --stat` sin salida). Leídos AGENTS.md, las secciones pertinentes de Informe.md y Gradle de app.
- Recorrido inspeccionado: `ExplorarScreen.kt`, campo `value=estado.texto` → `onValueChange` → callback con reinicio de scroll → `AppNavHost.kt`, `MainViewModel::buscar` → `actualizarExplorar` → escritura/lectura de `SavedStateHandle` → filtrado → `StateFlow` → `collectAsState` → valor del campo.
- `buscar` reemplaza la consulta completa del tipo activo, con límite de 500 caracteres. El filtrado normaliza para comparar, no para modificar el texto visible. Las escrituras del handle y la asignación del estado son síncronas; la lectura de preferencias conserva las consultas.
- No se modificó producción, no se añadió debounce, instrumentación ni dependencias. Tampoco se añadió una prueba de regresión que pretendiera demostrar un defecto todavía no aislado.

## Comprobado en esta sesión

- `adb devices -l`: lista vacía. No se ejecutaron escritura, pegado, limpieza, cambio de tipo ni reproducción antes/después en Android. No se obtuvieron trazas runtime.
- `gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest --console=plain`: **BUILD SUCCESSFUL**, 48 tareas (1 ejecutada, 47 al día), 10 s. Compilación/lint mayoritariamente reutilizan resultados; `testDebugUnitTest`: **NO-SOURCE**, no equivale a una suite aprobada.
- La evidencia histórica de Informe.md sigue siendo histórica: pérdidas en entrada incremental y 12 pegados exactos. No se repitió la matriz.

## Conclusión y pendiente

**Causa no aislada.** La inspección no demuestra dónde aparece la primera divergencia. Ni la conflación del Flow ni la diferencia entre métodos bastan para responsabilizar a la app o al helper. Sin dispositivo no puede confirmarse la hipótesis de retorno tardío al campo, ni descartarse una divergencia previa al callback. Se detiene la investigación sin arreglo especulativo.

### Prueba manual breve (pendiente, no ejecutada)

Usar el mismo emulador/catálogo del informe, sin borrar datos ni cambiar preferencias. Anotar Android, IME y ajustes actuales. En Explorar → Proyectos, dejar categoría/año en Todos (anotar los valores anteriores para reponerlos).

1. Enfocar el buscador y vaciarlo una vez. Con pulsaciones humanas sobre Gboard visible, escribir `ENSAYOS` a ritmo normal. Anotar texto exacto, correcciones del IME y resultados, sin corregir antes de registrarlo.
2. Vaciarlo una vez y escribir `ENSAYOS` rápidamente con el mismo método. No usar ADB para las letras. Registrar igual.
3. Vaciarlo una vez y pegar `ENSAYOS` completo con el menú Pegar. Debe quedar exactamente esa cadena, con un resultado. No pegar letra a letra. Son tres intentos, no una nueva matriz.
4. Pulsar limpiar búsqueda/filtros: comprobar campo vacío y catálogo sin filtros. Pegar `PROCESOS`: comprobar texto exacto y un resultado.
5. Cambiar a Capacidades, escribir `control` y volver a Proyectos: debe seguir `PROCESOS`. Volver a Capacidades: debe seguir `control`. Limpiar allí y comprobar que Proyectos conserva `PROCESOS`. Reponer filtros iniciales al terminar; no cambiar «Recordar filtros».

Si aparece una pérdida, guardar un vídeo breve del intento íntegro, texto pretendido/visible y cadencia, sin datos personales. El ensayo humano confirma o no el síntoma, **no localiza por sí solo la causa**. Para atribuirla se requiere una sesión posterior con dispositivo y trazas acotadas de texto ficticio: argumento de onValueChange, entrada de buscar, handle tras guardar, estado publicado y valor aplicado en la UI. Considerar que depuración/logs alteran la temporización; retirarlos al terminar. Restauración y preferencias siguen sin nueva validación runtime.
