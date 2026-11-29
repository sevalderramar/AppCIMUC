# Etapa 3 — Respaldo local de un aporte (2026-11-29)

## Realizado y flujo para defensa

- Se conserva «Fuente o respaldo (opcional)» como texto. Solo en el aporte se añade
  «Seleccionar respaldo», nombre, «Quitar respaldo» y aviso explícito de que no se sube/envía.
- UI usa `rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument())`:
  Storage Access Framework (`ACTION_OPEN_DOCUMENT`), un documento PDF o `image/*`.
  El usuario concede acceso a esa URI específica; no hacen falta permisos generales
  `READ/WRITE_EXTERNAL_STORAGE` ni `READ_MEDIA_*`. Manifiesto y dependencias sin cambios.
- UI consulta MIME y `OpenableColumns.DISPLAY_NAME` con ContentResolver en `Dispatchers.IO`;
  si falta el nombre usa «Archivo sin nombre». Abre/cierra un stream y lee **solo un byte**
  para comprobar acceso. No convierte URI a ruta ni copia el contenido a memoria/archivos.
- El ViewModel de la entrada existente de detalle conserva únicamente URI String/nombre/error
  en el formulario. No recibe Activity, Context ni ContentResolver. Sobrevive a la rotación
  del flujo, no a muerte de proceso. Sin DataStore, SavedStateHandle ni permisos persistentes.
- Cancelar devuelve null y no modifica nada; reemplazar/quitar afecta solo el respaldo.
  Lectura/selector fallidos muestran error y conservan el anterior. El error es independiente
  de los cuatro obligatorios y no impide un aporte válido. Cerrar/finalizar restablece el formulario,
  incluida selección/error. La coroutine de lectura se cancela al salir de la hoja.
- El registro final sigue siendo **simulado**, sin envío real, copia del archivo ni cambio de cupos.
  No se modificaron backend, Docker, catálogo, rutas o preferencias.

## Comprobado realmente

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest --console=plain
& docs/validacion/preferencias/EjecutarChecks.ps1 -Prueba docs/validacion/respaldo/RespaldoChecks.kt -Clase RespaldoChecksKt
```

- Gradle **BUILD SUCCESSFUL**, 45 s, 48 tareas (20 ejecutadas). Lint: **0 errores/9 advertencias**
  existentes. `testDebugUnitTest` **NO-SOURCE**, no una suite aprobada.
- Harness nuevo: **29 comprobaciones JVM correctas**, usando VM/estados reales; selección,
  cancelación con/sin previo, reemplazo, quitar, error conservando previo, validación intacta,
  cierre/reapertura, finalización con/sin respaldo y rechazo de operaciones fuera de aporte.
  No simula ContentResolver, permisos ni lifecycle Android.
- Regresión `Historia2Checks.java` compilada con javac y ejecutada contra clases actuales:
  **86 comprobaciones correctas** de participación/validaciones/recursos, no pruebas de UI.
  Se mantuvo constructor JVM anterior de FormularioParticipacion con `@JvmOverloads`.
- APK SHA-256: `F0A7EA57B53784364A88D96584DD0CDEF13345DA901A5EEAFBD527003FA4B850`.

### Recorrido Android ejecutado

`adb -s emulator-5554 install -r ...app-debug.apk`: Success, sin desinstalar ni borrar datos.
Arranque `am start -W`: Status ok. Emulador Android **17**, 1080×2400, proyecto
`proy-energia`, formulario aporte. Acciones ADB sobre UI y selector DocumentsUI real,
no una prueba humana independiente ni suite instrumentada.

Archivos sintéticos creados en Temp/opencode y copiados sin sobrescribir existentes a Downloads:
`appcimuc-etapa3-demo-20261129.pdf` (600 bytes) y `.png` (68 bytes).
Formulario ficticio: Demo, demo@example.test, Ensayo, Ficticio, Referencia.

| Comprobación ejecutada | Resultado observado |
|---|---|
| Seleccionar PDF desde Downloads | Vuelve al aporte y muestra nombre correcto; fuente y campos conservados. |
| Abrir selector y cancelar con Atrás | PDF anterior y fuente textual conservados. |
| Elegir PNG | Sustituye PDF; no muestra ambos. Fuente conservada. |
| Quitar PNG | Desaparecen nombre y acción Quitar; fuente/formulario conservados. |
| Seleccionar PDF y rotar a horizontal | PDF y fuente continúan tras desplazar el cuerpo para verlos. [Captura inspeccionada](rotacion-emulador.png). |
| Volver a vertical y finalizar | Aparece confirmación simulada. Reabrir muestra formulario sin respaldo. |
| Seleccionar PNG, cerrar con X y reabrir | No reaparece archivo ni acción Quitar. |

Se restauraron y releyeron ajustes originales: `accelerometer_rotation=1`, `user_rotation=0`.
Se cerró el formulario al terminar. Los dos archivos ficticios permanecen en Downloads;
no se borraron archivos para limpiar las pruebas. Solo se inspeccionaron pantallas del flujo/selector.

Incidencias del helper, no defectos demostrados de producción: los EditText exponen la descripción
en un nodo semántico hijo, y algunas primeras aserciones buscaban elementos todavía fuera de pantalla;
se corrigió el selector del helper y se desplazó hasta ellos antes de comprobar. El helper temporal
no forma parte de la app. No se repitió la matriz ni se investigó la entrada automatizada del buscador.

## Límites y pendiente

- Proveedor que omita DISPLAY_NAME, MIME desconocido, permiso revocado, archivo inaccesible,
  fallo del selector o excepción real de lectura: **manejados en código, no provocados en dispositivo**.
  El harness comprueba la transición de error, no la llamada real al proveedor. Pendiente probarlos
  con un proveedor de documentos controlado que pueda devolver esos resultados, manteniendo
  una selección previa y verificando mensaje, conservación de campos y posibilidad de finalizar.
- La comprobación de MIME confía en el proveedor; no analiza firmas, contenido, seguridad o veracidad.
  Un tipo no identificado/soportado se rechaza sin sustituir el anterior.
- No se garantiza acceso tras revocación externa, reinicio/muerte de proceso o salida definitiva del flujo;
  se eligió explícitamente no retener permisos. El usuario puede volver a seleccionar.
- No hay vista previa, carga al servidor ni almacenamiento de contenido. No hay nueva validación
  de archivos obligatoria ni promesa de recepción institucional.
- Diff final revisado: sin archivos eliminados ni eliminaciones inesperadas; las sustituciones
  puntuales son firmas/campos ampliados. `git diff --check` y comprobación de textos nuevos sin
  errores (solo avisos LF/CRLF locales). Cambios previos conservados; sin commits ni push.
