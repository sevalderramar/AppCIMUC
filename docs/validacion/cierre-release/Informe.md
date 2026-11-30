# Cierre funcional de release — 2026-11-30

**Vigencia:** este registro describe la APK anterior al retiro. La verificación actual de la
release sin Crossref (pruebas/cobertura, firma y CRUD) está en
[Postretiro-verificacion.md](Postretiro-verificacion.md). El requisito de API externa mediante
Retrofit sigue **pendiente**; el backend propio no lo sustituye. Resultados históricos intactos.

## Resultado

**Cierre parcial: destino editorial del DOI pendiente.** CRUD, contraste GET/SQL,
error/conservación/reintento manual, consulta Crossref, SAF y comunicación de simulación
ejecutados desde la APK release existente. No se declara aprobado el destino del DOI.
No se detectó un defecto de producción en los recorridos ejecutados; no se modificó código.

Interacción mediante ADB/uiautomator, con capturas y XML; no equivale a una prueba humana
independiente. Las condiciones personales del navegador no fueron aceptadas por el agente.
No se repitieron auditorías, pruebas unitarias, cobertura, lint ni compilación.
Se leyeron primero `../cobertura/ESTADO.md` y las evidencias de release 4.7.

## Identificación y correspondencia

| Dato | Valor |
|---|---|
| APK | `app/build/outputs/apk/release/app-release.apk` |
| Tamaño | 9 765 905 bytes |
| SHA-256, al inicio y final | `3446bbb77edcac5854a46b1c229510cf19cf7003726d54b7a2bdc5b23adfd9e0` |
| Versión / paquete | 1.0 (1) / `com.example.appcimuc` |
| HEAD al inicio | `2defad0e51fcf8472228523a1f19727b22c6dea1` |
| Último commit Android | `bf5a8a6965f0adc1c4526555fc7ecb29031ee2f5` |
| URL compilada | `http://10.0.2.2:8082/` |

El hash coincide exactamente con el release firmado acreditado en 4.7. `git diff bf5a8a6 --
app build.gradle.kts settings.gradle.kts gradle.properties gradle` no produjo diferencias.
El único cambio inicial era README (196 adiciones / 16 eliminaciones), conservado.
BuildConfig generado indica `DEBUG=false`, `BUILD_TYPE=release`; el paquete instalado no
tiene flag DEBUGGABLE. Instalación y arranque de la APK existente: Success / Status ok.
**No se reconstruyó.** Firma y certificado se reutilizan de 4.7, no son una nueva auditoría.

## Entorno y cuidado de datos

- SDK/emulador ya disponibles, Android 17/API 37, 1080×2424, densidad 420.
- Primer intento: `Pixel_10a -datadir <temporal> -no-snapshot -no-snapshot-save` **no aisló**
  su partición de datos: `hardware-qemu.ini` seguía apuntando al userdata original.
  La instalación dio `INSTALL_FAILED_UPDATE_INCOMPATIBLE` por debug existente.
  No se desinstaló ni borró dato alguno; se cerró ese emulador sin guardar snapshot.
  El arranque normal sí puede actualizar archivos internos del AVD; no se afirma identidad
  binaria del disco anterior/posterior.
- Recorrido válido: AVD nuevo `Cierre_release_20261130`, `emulator-5556`, sin snapshots,
  datos en `%LOCALAPPDATA%/Temp/opencode/cierre-release-20261130/avd/`.
  `hardware-qemu.ini` confirmó esa partición nueva. Instalación release limpia, sin desinstalar.
  AVD/archivos nuevos conservados para una posible reanudación; no se borraron AVD existentes.
- Ambos PostgreSQL estaban healthy: se conservaron sin reinicios.
  Puertos 8081/8082 inicialmente libres. Se iniciaron JAR existentes, sin compilarlos:
  Catálogo PID 31412; Participación PID 31872, luego 34196 tras el fallo controlado.
- Participación usó exclusivamente `appcimuc_participacion_test`, vacía al inicio.
  Catálogo usó su base existente. Servicios limitados a 127.0.0.1.
- Arranque: variables de `backend/.env` en el entorno de cada proceso, sin imprimir/copiar
  secretos; método descrito en `../postulacion-remota-20261129/Informe.md:44–66`.
- Marcador exclusivo **CR3011A7**, correo `cr3011a7@example.test`,
  institución `DemoUC`, motivación `PruebaCR3011A7`, proyecto `proy-energia`.

## Resultados ejecutados

| Comprobación desde release | Resultado y evidencia |
|---|---|
| Error al crear, conservación de campos | Se detuvo únicamente la JVM propia de Participación. `20-error` muestra los cuatro valores intactos y aviso de posible duplicación. `sql-tras-fallo.txt`: ninguna fila propia. `19` todavía muestra envío, no acredita el error. |
| Recuperación sin envío automático | Se reinició el mismo JAR contra la misma base. `get-antes-reintento.json` tiene 0 registros; `21` mantiene formulario/error antes de pulsar. |
| Crear mediante reintento manual | Pulsación explícita «Reintentar solicitud». `22`: confirmación del backend local con UUID `6094a13e-9c76-424c-8d3f-79bfd4b3d980`. GET/SQL coinciden: PENDIENTE, versión 0, cuatro campos ficticios (`get-creada.json`, `sql-creada.txt`). |
| Listar / consultar | `24-listado`: 1 solicitud propia; `25-detalle`: UUID, campos y versión 0. |
| Editar | Desde detalle se sustituyó nombre por `CR3011A7edit` y se pulsó Guardar. `29`: cambio confirmado, versión 1; `get-editada.json` y `sql-editada.txt` coinciden, otros campos conservados. |
| Cancelar | Diálogo `30`, pulsación Confirmar; `31`: CANCELADA, versión 2, campos deshabilitados. GET/SQL coinciden (`get-cancelada.json`, `sql-cancelada.txt`). |
| Eliminar | Diálogo `32`, pulsación Confirmar; `33`: eliminación confirmada y lista vacía. GET posterior 404 (`get-eliminada.txt`); SQL por UUID sin filas y total 0 (`sql-final.txt`). No se hizo limpieza masiva. |
| Cupos intactos | GET de `proy-energia` antes/después: 2 (`cupos-inicial.json`, `cupos-tras-crud.json`). SQL directo posterior confirma 2 (`sql-cupos.txt`). |
| Crossref real | `68` y `76`: referencias con título/año/DOI y advertencia de fuente externa sin selección institucional. Primera: Cross Laminated Timber, 2021, DOI `10.4324/9781003108597`. |
| Abrir DOI | El botón abrió Chrome; `doi-intent.txt` conserva lanzamiento HTTPS doi.org. `70` y `77` muestran primer uso/condiciones. **Destino editorial no comprobado.** |
| SAF seleccionar | DocumentsUI → Downloads → PDF sintético propio. `49` selector; `50` nombre `CR3011A7-respaldo.pdf` y Quitar respaldo. Solo acceso/selección, no renderizado integral del PDF. |
| SAF reemplazar / quitar | `52`: PNG sustituye al PDF; `53`: desaparece nombre/Quitar, vuelve selección opcional. Quitar selección no borra el archivo del proveedor. |
| Contacto simulado | Formulario `35`, resumen `42`, confirmación `43`: «Solicitud simulada… No se envió un correo real» y no representa recepción por CIM UC. |
| Aporte simulado | `45` advierte simulación/no evaluación institucional; `65` confirma simulación, sin envío de datos/correos. SAF avisa selección local/no subida (`46`, `53`). |

### Incidencias del procedimiento (no defectos acreditados de la app)

- El primer `input text` rápido perdió caracteres; después hubo coordenadas obsoletas por
  transición del teclado y un toque a etiqueta en vez del campo. Se corrigió la preparación
  usando entrada por carácter y volcados entre cambios de foco. `18` acredita los cuatro
  valores correctos antes del primer envío; no se enviaron los borradores mal introducidos.
- Un arrastre hacia abajo cerró la hoja de aporte (`54`); se reabrió y completó (`55–65`).
  La selección/reemplazo/eliminación SAF ya estaba acreditada antes del cierre (`50–53`).
- Tras solicitar intervención personal en Chrome, el usuario indicó haberla completado,
  pero volvió a aparecer el primer uso (`77`). `71–74` incluyen cambios de pantalla durante
  capturas: **no se usan para acreditar destino ni coherencia visual XML/PNG**.
  Ante la segunda solicitud de intervención, el usuario preguntó por la necesidad documental
  de bibliografía; no se aceptaron condiciones ni se continuó simulando esa aceptación.
  XML y PNG se capturan secuencialmente; no son instantáneas atómicas.

## Bibliografía: requisito, propuesta y material curricular

`../bibliografia-externa-20261129/Informe.md:9–13` dice que se implementó una **propuesta
autorizada por el usuario**, y explícitamente no se atribuye a material curricular ausente.
README y DevLog describen la función existente; no demuestran una exigencia del caso o rúbrica.
No se localizó en los documentos disponibles del repositorio una obligación de usar
**Crossref/bibliografía externa**. Sigue pendiente aportar la rúbrica original para determinar
si se exige alguna API externa. La consulta sirve para referencias reales y demostración de
integración, pero no participa en el CRUD. No se eliminó ni ocultó esta funcionalidad:
la pregunta del usuario no es autorización para retirarla o generar otra APK.

## Limpieza y restauración

- Única solicitud creada: UUID anterior. Cancelada y eliminada **desde UI release**; GET 404,
  SQL sin fila propia y total 0. Contacto/aporte no generaron solicitudes remotas.
- Eliminados solo los dos archivos sintéticos propios de Download y los temporales propios
  `/sdcard/cierre-release.{xml,png}`. Evidencias locales conservadas.
- No se cambió red, rotación, tamaño de fuente ni preferencias del sistema.
  Red inicial/final: avión 0, wifi 1, datos 1.
- Cerrado el AVD aislado sin snapshot. Detenidas solo las JVM propias 31412 y 34196:
  servicios HTTP vuelven a detenidos; contenedores siguen healthy.
  `restauracion.txt` registra el cierre; su `adb devices` inmediato aún vio el dispositivo
  mientras terminaba. Comprobación posterior: lista vacía y 8081/8082 sin listeners.
- Sin desinstalaciones, wipe, borrado de volúmenes, Trello, commits ni push.

## Archivos, defensa y pendientes

Creada esta carpeta con informe, helper de interacción, respaldos/evidencias XML/PNG,
GET/SQL y restauración; anexos en README y DevLog local ignorado.
Sin cambios en fuentes, Gradle, versiones, dependencias ni la APK.
Se conservan incluso capturas de preparación no concluyentes, con los límites anteriores.
Revisión final: `git diff --check` sin errores (solo aviso LF→CRLF de README);
`git diff --name-status` sin eliminaciones de archivos. README pasó de 196/16 a 207/16:
las 16 líneas eliminadas ya eran parte del cambio previo del usuario, no de este cierre.
Carpeta nueva: 176 archivos de evidencia/documentación (~19,8 MB) antes de este anexo.
DevLog continúa ignorado por Git.

Defensa oral: Compose → ViewModel → repositorio HTTP → Participación → PostgreSQL;
el UUID/versiones confirmados vuelven a UI y se contrastan por GET/SQL. Catálogo valida
elegibilidad sin descontar cupos. Contacto/aporte solo simulan; SAF solo referencia contenido
local; Crossref consulta metadatos y DOI delega al navegador.

Pendiente: completar personalmente primer uso del navegador y comprobar destino DOI desde
release; decidir sobre bibliografía solo con autorización y, para afirmar obligatoriedad,
con la rúbrica original. No es una APK productiva: depende de backends locales del emulador.
No se extienden resultados a dispositivos físicos ni a escenarios no ejecutados.

Commit sugerido, **no realizado**: `docs: registra cierre funcional parcial de release y pendiente DOI`.

## Cambio de alcance posterior — retiro autorizado

El usuario autorizó posteriormente retirar la funcionalidad completa de bibliografía externa.
Este informe y su APK/hash se conservan como evidencia **anterior al retiro**: ya no describen
las fuentes actuales. El destino DOI no fue aprobado; dejó de pertenecer al nuevo alcance.
Nueva APK y comprobaciones en [Retiro-bibliografia.md](Retiro-bibliografia.md).
