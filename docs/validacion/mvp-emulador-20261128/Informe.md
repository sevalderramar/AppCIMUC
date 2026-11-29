# Etapa 1 — ejecución real del MVP en Pixel_8

Fecha local de ejecución: **2026-11-28**, iniciada aproximadamente a las 23:19 (UTC−03). Android informa hora UTC del 29 de noviembre en algunos registros; no son ejecuciones distintas. La carpeta conserva la fecha local de inicio.

## Resultado y fuentes

**24 casos Aprobados por ejecución, 1 Fallido reproducible y 3 No ejecutados**, según la matriz añadida a [PRUEBAS_MVP.md](../../PRUEBAS_MVP.md#etapa-1--verificación-real-en-emulador-2026-11-28). No son porcentajes de cobertura ni equivalen a aprobación de EP3/EP4/EP5.

Se aplicó AGENTS.md y se continuó la auditoría previa sobre el mismo árbol local. Requisitos de evaluación proceden de la transcripción del usuario, no de PDF originales. La documentación histórica, código/Gradle y documentos/modelo del equipo revisados en la auditoría se mantienen como contexto; aportes y postulaciones son propuestas del equipo implementadas como simulaciones, no solicitudes institucionales reales.

## Identificación reproducible

- Rama: `main`.
- HEAD: `90f2929ad796b02ea12592bd7c7734d9954880b0`.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- SHA-256: `292531813B20A792864EB1AB5F466777ED714483335522A6C270C139D1A69689`.
- Árbol local con cinco archivos de producción modificados antes de empezar y dos JPG sin seguimiento. Ver `git-inicial.txt`, `diff-inicial.patch`, `version.txt` e `imagenes.txt`.
- `git-inicial.txt` se guardó después de crear esta carpeta y copiar la salida Gradle, por lo que ya incluye la propia carpeta de evidencias como no seguida. El estado previo observado en consola tenía únicamente los cinco archivos de producción y drawable-nodpi; no se confunde la carpeta creada en esta etapa con trabajo previo del usuario.
- `assembleDebug`: BUILD SUCCESSFUL, 35 tareas UP-TO-DATE. Sin cambio de dependencias o configuración. No se ejecutaron nuevos tests ni se calculó cobertura.
- AVD elegido: Pixel_8 existente; alternativo disponible Pixel_10a, no usado. Ambos apuntaban a imagen android-37.0. Serial fijado en todos los comandos: **emulator-5554**.
- Android 17 / API37, 1080×2400, 420 dpi. Emulador iniciado sin wipe-data y con `-no-snapshot-save`; no se borró ningún archivo de datos ni se desinstaló la app.

## Método y comandos

Instalación/apertura:

```powershell
.\gradlew.bat :app:assembleDebug --console=plain
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 shell am start -W -n com.example.appcimuc/.MainActivity
```

Control mediante un helper temporal de PowerShell fuera del proyecto (`%LOCALAPPDATA%/Temp/opencode/MvpStage1Device_20261128.ps1`), no una suite añadida al MVP. Verifica foco en `com.example.appcimuc`, obtiene nodos/bounds por UIAutomator y acciona únicamente selectores observados. Cada acción y captura se registra con hora en `recorrido.txt`. Las entradas pausadas usan un comando `input text` por carácter y pausa de 180 ms más el coste de ADB. No se introdujeron datos personales.

Las capturas PNG proceden de `screencap -p` real del emulador; XML de `uiautomator dump`. No son mockups ni reconstrucciones del código. PNG y XML se obtienen secuencialmente con guarda de foco, no como una captura atómica de cada frame de animación. Se inspeccionaron visualmente capturas clave de teclado, confirmaciones, filtros y horizontal. No se infiere una animación completa de una imagen fija.

### Preferencias: inicio nuevo, no restauración de tarea

Primero se usó:

```text
adb -s emulator-5554 shell am start -W -f 0x10008000 -n com.example.appcimuc/.MainActivity
```

Flags `NEW_TASK | CLEAR_TASK`: elimina el estado anterior de la tarea y crea Activity/VM nuevos; el sistema puede reutilizar el número de tarea y el proceso. Los registros muestran ActivityRecord distinto. No borra datos de la aplicación.

Después se confirmó también un **inicio frío sin tarea previa**:

```text
adb -s emulator-5554 shell am force-stop com.example.appcimuc
adb -s emulator-5554 shell pidof com.example.appcimuc
adb -s emulator-5554 shell dumpsys activity activities
adb -s emulator-5554 shell am start -W -n com.example.appcimuc/.MainActivity
```

Se verificó PID ausente y cero entradas de actividad activa del paquete antes de abrir. Con recordar=true se pasó de PID 19156 a 5410 y se recuperó Materiales/2026 sin búsqueda; con recordar=false, de 5410 a 5865 y se recuperó Todos/Todos, tres resultados. `j-proceso-activo.txt` y `j-proceso-inactivo.txt` incluyen arranques COLD y SHA-256 del archivo DataStore real, consultado con `run-as` en modo lectura. No se alteró ese archivo directamente.

**Force-stop no prueba restauración después de muerte de proceso conservando la tarea**: elimina la tarea. Ese tercer procedimiento permanece No ejecutado. La rotación se hizo antes, con PID 19156 estable y sin force-stop, comprobando catálogo/contacto/postulación.

### Fuente, rotación y teclado

Valores originales y restaurados coinciden en `ajustes-originales.txt` y `ajustes-restaurados.txt`:

```text
font_scale=1.0
accelerometer_rotation=1
user_rotation=0
show_ime_with_hard_keyboard=0
```

Se probó temporalmente `font_scale=1.5`, bloqueo de rotación con `user_rotation=1` (horizontal), y teclado visible con `show_ime_with_hard_keyboard=1`. Los cambios se hicieron por comandos del emulador dedicado, nunca en un teléfono personal. El procedimiento combinado horizontal/150%/IME quedó incompleto respecto de pulsar ambos botones finales: no se aprueba esa combinación.

## Defecto reproducido

### D-01 — caracteres perdidos con entrada rápida ADB (impacto medio)

Precondiciones: APK identificada, Pixel_8/API37, vertical, fuente 1.0, Explorar → Proyectos; buscador visible. En las repeticiones finales se conservaron filtros Materiales/2026. No se envía información ni se modifica producción.

Pasos:

1. Enfocar buscador.
2. Seleccionar todo con `adb -s emulator-5554 shell input keycombination 113 29` (Ctrl+A) y borrar con `input keyevent 67`.
3. Inyectar una ráfaga: `adb -s emulator-5554 shell input text ENSAYOS`.
4. Ocultar IME con Atrás y leer el valor real mediante UIAutomator.
5. Repetir los pasos 1–4 tres veces.
6. Como control, borrar e introducir la misma cadena con comandos separados por carácter y pausa de 180 ms.

Esperado: `ENSAYOS` exactamente en las tres ráfagas y en el control.

Obtenido:

| Intento | Valor en EditText | Evidencia |
|---|---|---|
| Ráfaga 1 | `ENSAO` | `78-entrada-rapida-intento1.png/.xml` |
| Ráfaga 2 | `ENSYOS` | `79-entrada-rapida-intento2.png/.xml` |
| Ráfaga 3 | `ENAYOS` | `80-entrada-rapida-intento3.png/.xml` |
| Control pausado | `ENSAYOS` | `81-entrada-pausada-control.png/.xml` |

Antes se observaron `ENAOS` para ENSAYOS y `zzeitne` para zzzinexistente (`06` y `07`). No se usaron esas entradas alteradas para aprobar el filtrado esperado: B y C se repitieron con texto pausado exacto.

Impacto: consulta alterada y resultados vacíos engañosos bajo la forma de entrada ensayada. **Causa no aislada**: no se afirma todavía si proviene de app/Compose, IME o comportamiento de inyección/API37. No se extrapola a escritura humana normal, otros dispositivos ni formularios. No se implementó ninguna corrección.

Siguiente comprobación mínima: reproducir con teclas del teclado visible y, si existe otra imagen Android utilizable, contrastarla, conservando comandos, cadena esperada y valor obtenido. Una eventual corrección requiere otra etapa autorizada y criterio de no perder caracteres más regresión de filtros/formularios.

## Otras observaciones, sin elevarlas a defectos reproducidos

- **Posición del catálogo:** el primer regreso desde un buscador aún enfocado desplazó 210 px la tarjeta con respecto a `06c`. La consulta y los filtros permanecieron. El regreso repetido sin foco mantuvo exactamente los bounds de la tarjeta (`38` y `38b`). No se afirma conservación exacta de píxeles ante cualquier cambio de foco/rotación.
- **Ventana extrema:** horizontal/150%/IME deja muy poco alto libre. Se pudo enfocar y escribir en campo final, pero no se completó la comprobación de ambos botones con teclado abierto. No se presenta como bloqueo confirmado ni como aprobado.
- No se realizó prueba específica de dobles pulsaciones ni muerte de proceso con tarea conservada. Tampoco toda la matriz histórica, todos los correos posibles, todos los gestos de cierre o rotación de cada formulario.

## Incidencias del control y nombres de evidencias

Se conservaron intentos incompletos sin borrar ni renombrar archivos:

- `01-inicio` muestra realmente Eficiencia de procesos al obtener el primer dump. La causa de esa pantalla previa no se aisló; no acredita Inicio. Se volvió por UI y `01b-inicio-real` sí muestra Inicio.
- `02-explorar` refleja posición previa del listado; los controles se alcanzan en `05` mediante scroll.
- `06-filtros-combinados` contiene `ENAOS`, no ENSAYOS. Evidencia correcta de B: `06b` y `06c`.
- `07-sin-resultados` contiene entrada rápida alterada. C se repitió con consulta exacta en `07b`; `08` registra la primera limpieza.
- `41-preferencia-antes` ya tenía recordar=true por datos preexistentes. La pulsación lo desactivó: `42-preferencia-activada` y `43-inicio-nuevo-recordar-activo` tienen nombre impreciso y muestran **false**, no true. Se contrastó el atributo checked y se repitió correctamente en `44/45`, más `82/83` con proceso nuevo.
- El swipe de Recientes no retiró #17; se registró el intento sin aprobarlo. El lanzamiento normal posterior no cerró Recientes; la guarda bloqueó cualquier pulsación fuera de la app. Después se volvió a Home solo en el emulador y se usaron los procedimientos de inicio nuevo documentados.
- La primera guarda de foco usaba un subcomando dumpsys sin mCurrentFocus en API37; se corrigió a dumpsys window. PowerShell trató stderr informativo de adb pull como error; se corrigió el helper, no la app.
- Después de force-stop, un conteo amplio encontró ocho referencias de RotationHistory. Se corrigió a entradas activas `* Hist`/resumed: cero. El registro conserva ambos conteos con su aclaración, sin ocultar el intento.
- `61-postulacion-horizontal150-boton` todavía no muestra el botón; `62` enfoca institución. El botón sin IME se alcanzó después y consta en `63`. No usar esos nombres como afirmación de éxito.
- `67-aporte-horizontal150-final` no alcanza todavía fuente/envío; `68` sí. No se afirma haber pulsado el envío con datos válidos en esta configuración.

## Conservación y entrega

- Se compararon 52 archivos de `app/src` y `gradle/` mediante SHA-256 con la instantánea inicial: **cero cambios**. Código y JPG previos intactos. Configuración/dependencias sin cambios en el diff final.
- Nuevos documentos/evidencias únicamente en esta carpeta; actualización acumulativa de `docs/PRUEBAS_MVP.md`; única modificación README: frase de fotografías. No se actualiza DevLog porque la autorización documental de esta etapa es más limitada.
- La edición puntual de README añadió también su salto de línea final, antes ausente; el texto de la última viñeta no cambió. Diff revisado sin eliminaciones nuevas de archivos ni cambios nuevos en producción. Los 20 renglones eliminados del diff de producción ya estaban al comenzar y se conservaron.
- Riesgo: JPG y cambios de producción previos no están en HEAD; los archivos sin seguimiento se preservan sin `git add`. El commit por sí solo no reproduce la APK local.
- No hubo git add, commit, push, borrado de datos, desinstalación, backend, Retrofit, recursos nativos nuevos ni pruebas nuevas en el proyecto.
- Se restauraron y verificaron los ajustes del emulador. Queda la app al frente con recordar=false y filtros Todos/Todos tras el último inicio frío; no se apagó el AVD ni se alteraron otras apps.

El siguiente paso propuesto es aislar D-01 y completar la combinación extrema pendiente, no ampliar funciones. Mensaje de commit sugerido, no realizado: `docs: registra verificación real del MVP en emulador y pérdida de entrada rápida`.
