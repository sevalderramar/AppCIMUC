# Contexto externo Wikipedia — 2026-11-30

## Realizado

Requisito de esta etapa: instrucción expresa del usuario. No se declara cumplimiento completo
de EP4 ni se deducen requisitos docentes adicionales. No se restaura Crossref.

Archivos nuevos bajo `app/src/main/java/com/example/appcimuc/`:
- `model/ContextoMaterial.kt`: fuente fija, modelo y resultado/error tipados.
- `repository/ContextoMaterialRepository.kt`: GET fijo, User-Agent sin datos personales,
  Gson, validación, exclusión mutua y espera `Retry-After` en memoria.
- `viewmodel/ContextoMaterialViewModel.kt`: StateFlow y acción manual; temporizador solo habilita botón.
- `ui/ContextoMaterialCard.kt`: texto plano en inglés y enlaces de atribución/licencia.

Ediciones puntuales: `ui/DetalleProyectoScreen.kt` y `ui/navigation/AppNavHost.kt`.
Solo el ID existente `proy-reciclaje` habilita tarjeta y ViewModel ligado al destino.
Se conserva la separación entre catálogo sintético, contexto externo y datos institucionales.
Sin dependencias nuevas, persistencia, backend ni cambios de versiones.

Pruebas nuevas: `ContextoMaterialRepositoryTest` (11) y `ContextoMaterialViewModelTest` (6).
`app/build.gradle.kts` excluye únicamente el nuevo Compose declarativo de JaCoCo,
igual que las pantallas existentes: red, validación, modelo y estados permanecen incluidos.
Se corrigió un cierre asíncrono en el helper del test previo
`PreferenciasFiltrosRepositoryTest`: `cancelAndJoin` antes de reabrir el archivo temporal.
No se cambió DataStore de producción.

## Comprobado

Git inicialmente limpio. Comando final, ejecutado desde raíz con dependencias disponibles:

```powershell
.\gradlew.bat :app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification :app:lintDebug :app:assembleRelease -PparticipacionReleaseUrl=http://10.0.2.2:8082/ --offline --console=plain
```

`BUILD SUCCESSFUL`. 86 pruebas JVM Android, 12 suites, sin fallos/errores/omitidas.
No son pruebas instrumentadas. No se repitieron suites backend ni CRUD completo:
sus fuentes y cableado no cambiaron.

JaCoCo: 929/989 líneas globales (**93,93%**), 679/862 ramas (**78,77%**).
Alcance lógico nuevo (clases ContextoMaterial, FuenteContextoMaterial, ErrorContextoMaterial,
ResultadoContextoMaterial y ConexionContextoMaterial, incluyendo clases generadas medidas):
130/135 líneas (**96,30%**). Se conserva el mínimo de **80% de líneas**; no se exige 80% de ramas.
Lint debug: **0 errores, 2 advertencias** de versiones existentes; no se actualizaron dependencias.
Informes: `metricas.json`, `jacoco-android.xml`, `lint-debug.xml`, `junit/`,
`gradle-verificacion.log`.

Primer intento: fixture HTTP 204 incorrecto con cuerpo; corregido a cuerpo vacío.
Segundo intento: carrera previa al reabrir DataStore; corregido cierre del helper.
Se conservan logs de ambos intentos y `datastore-fallo.xml`, no se ocultan fallos previos.

Pruebas nuevas cubren respuesta válida y extracto intacto, campos/tipos/idioma ausentes o
inválidos, URL ajena/HTTP/credenciales/puerto/query/fragmento, JSON inválido, HTTP y
redirecciones no seguidas, timeout y conexión rechazada, exclusión concurrente, cancelación,
Retry-After en segundos y fecha, espera sin nuevas peticiones, inicio inactivo, carga,
error y recuperación exclusivamente manual. El test GET verifica ruta, User-Agent,
ausencia de autorización y cuerpo vacío.

### Release e interacción Android real

APK: `app/build/outputs/apk/release/app-release.apk`, **9.765.905 bytes**.
SHA-256: `8de6f00ad9a3090670da575a806aee7bbc0c1a02aadfe52cce0bcd44dc27d6ce`.
`apksigner verify --verbose --print-certs`: firma v2 válida, un firmante
(`firma-release.txt`). Certificado SHA-256:
`68d065303cab3bbfdba5771bed728f56d305ee632233d7811513c1eaf904ee5a`.

APK anterior preservada antes de generar:
`%LOCALAPPDATA%\Temp\opencode\wikipedia-material-20261130\app-release-anterior-f0f0c1d.apk`,
SHA-256 `f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e`.
La nueva también se conserva en ese directorio como `app-release-wikipedia.apk`.

Emulador aislado existente `Cierre_release_20261130`, serial `emulator-5556`.
Android 17 / API 37 (`dispositivo.txt`); no se cambiaron SDK del proyecto.
Instalación incremental `adb install -r`, sin desinstalar, limpiar datos ni cambiar versiones.
Se extrajo la APK instalada con `pm path` y `adb pull`: SHA-256 idéntico al generado.

Evidencias PNG/XML numeradas:
- `01`–`05`: inicio release, exploración por 2025, detalle y tarjeta antes de consultar.
- `06`–`07`: pulsación Consultar y extracto real de “Particle board” en inglés.
- `08`–`09`: rotación y regreso a vertical conservando resultado.
- `10`: Wi-Fi y datos desactivados, nueva pulsación y error de conexión con Reintentar.
- `11`: red restaurada; sigue el error, sin consulta automática.
- `12`: Reintentar manual recupera título, extracto, atribución y licencia reales.

Inspección de captura `12`: texto legible, sin truncamiento del extracto y enlaces visibles
al desplazar. Las imágenes ilustrativas del catálogo previo permanecen fuera de esta tarjeta;
no se descargan imágenes de Wikipedia. Buffer crash consultado: vacío.
Se restauraron Wi-Fi, datos y rotación automática a sus valores iniciales.
Se cerró únicamente el emulador iniciado para esta etapa. `hashes-apk.txt` conserva
las tres huellas y `crash.txt` el buffer consultado.

Revisión final del diff: sin archivos eliminados/renombrados ni eliminaciones inesperadas;
`git diff --check` correcto (solo avisos de conversión futura LF/CRLF).
README y DevLog actualizados de forma puntual/acumulativa. `DevLog.md` está ignorado
por la regla existente `.gitignore:23`; se conserva actualizado localmente sin forzar su inclusión.

## Atribución y límites

Endpoint: `https://en.wikipedia.org/api/rest_v1/page/summary/Particle_board`.
Documentación: https://www.mediawiki.org/wiki/Page_Content_Service#JSON_endpoints
Política User-Agent: https://foundation.wikimedia.org/wiki/Policy:Wikimedia_Foundation_User-Agent_Policy
Reutilización: https://foundation.wikimedia.org/wiki/Policy:Terms_of_Use/en#7._Licensing_of_Content

Texto original en inglés, **sin modificaciones**, sin traducción ni imágenes externas.
Fuente: [Wikipedia y sus colaboradores](https://en.wikipedia.org/wiki/Particle_board).
Licencia: [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
La atribución usa enlace al artículo; desde allí se accede a su historial de colaboradores.
Las capturas de extractos incluidas aquí conservan esa atribución.

Información externa general: no confirma materiales utilizados en el proyecto sintético,
no representa certificación ni contenido institucional de CIM UC.
El proveedor puede modificar contenido/disponibilidad y limitar consultas. Se bloquean
redirecciones; si cambia la URL, se informa error en vez de seguir un host no validado.
Retry-After se prueba con servidor HTTP local simulado; **no se provocó rate limiting real**
en Wikipedia. El bloqueo se pierde al terminar el proceso, pues no hay persistencia.
El resultado se mantiene al rotar, no tras muerte de proceso o retirada del destino.
Carga breve comprobada por tests; no se obtuvo captura aislada de carga en la red real.
Los enlaces están validados/cableados; no se acredita navegación completa en un navegador externo.
Sin prueba en teléfono físico ni auditoría exhaustiva de accesibilidad.
CRUD release/backend conservan su evidencia anterior, no una nueva ejecución.
No se declara cumplimiento total de EP4. Sin commits ni push.
