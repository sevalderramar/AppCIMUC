# Verificación posterior al retiro de Crossref — 2026-11-30

## Resultado vigente

**Ejecutado:** pruebas JVM restantes, reportes y tres umbrales JaCoCo, firma de la APK
posterior al retiro y CRUD completo desde esa release con contraste GET/SQL y limpieza propia.
No se reprodujo defecto ni se modificaron funcionalidades, fuentes, dependencias o versiones.
No fue necesario reconstruir la APK. Se conservaron todos los cambios y evidencias anteriores.

**Pendiente explícito: el requisito de consumir una API externa mediante Retrofit queda
pendiente tras retirar Crossref. El backend propio de AppCIMUC NO sustituye ese requisito.**
No se integró otra API. Esta comprobación no acredita la totalidad de requisitos académicos.
La fuente original de la rúbrica sigue pendiente de adjuntar; el pendiente se registra conforme
a la instrucción expresa del usuario, sin inventar contenidos docentes.

## Pruebas y cobertura actuales

Suites completas, sin filtros `--tests`, con `--rerun-tasks` para ejecutar realmente las pruebas
y regenerar reportes/umbrales (no reutilizar un resultado UP-TO-DATE):

```powershell
# Raíz
.\gradlew.bat :app:jacocoDebugUnitTestReport :app:jacocoDebugUnitTestCoverageVerification `
  --rerun-tasks --offline --console=plain
# backend/catalogo-service
.\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification `
  --rerun-tasks --offline --console=plain
# backend/participacion-service
.\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification `
  --rerun-tasks --offline --console=plain
```

| Módulo | Suites / pruebas | Fallos / errores / omitidas | Líneas cubiertas / total | Ramas cubiertas / total | Umbral LINE 80% |
|---|---|---|---|---|---|
| Android (JVM debug, alcance lógico) | 10 / **69** | 0 / 0 / 0 | 802/857 = **93,58%** | 577/753 = **76,63%** | Pasó |
| Catálogo | 3 / **13** | 0 / 0 / 0 | 27/31 = **87,10%** | 6/6 = **100,00%** | Pasó |
| Participación | 4 / **56** | 0 / 0 / 0 | 133/135 = **98,52%** | 56/74 = **75,68%** | Pasó |
| **Total, suma de contadores** | **17 / 138** | **0 / 0 / 0** | **962/1023 = 94,04%** | **639/833 = 76,71%** | Los 3 módulos pasan |

Salidas reales: Android BUILD SUCCESSFUL 26 s (26 tareas ejecutadas); Catálogo 41 s
(7 ejecutadas); Participación 46 s (8 ejecutadas). Los backends emitieron el aviso OpenJDK
de class sharing/Mockito; Participación, tres advertencias de método JSON de test deprecado.
Son advertencias: salida Gradle 0 en los tres procesos.

JaCoCo **0.8.13**, mismas reglas/exclusiones actuales y umbral mínimo **0,80 de líneas**.
Android excluye generado/entrada/tema/Compose declarativo; `ui/navigation/Routes` sigue incluido.
Backends excluyen `*Application*`. No se añadieron exclusiones para mejorar porcentajes.
No hay umbral de ramas. No se ejecutaron `postgresTest` ni `localFlowTest`, y el CRUD manual
de release **no se incorpora** a esta medición JVM.

Los resultados anteriores se mantienen como históricos: Android 94 pruebas, 959/1024 líneas
(93,65%) y 771/980 ramas (78,67%) antes del retiro; total anterior 163 pruebas, 94,03% líneas.
No son una regresión de 25 pruebas: se retiraron las cinco clases específicas de la función
eliminada. El universo de código también cambió; no se comparan porcentajes como idéntico alcance.

Evidencias nuevas:

- `postretiro-metricas.json`: contadores absolutos de los XML, conteos JUnit.
- `postretiro-{android,catalogo,participacion}-tests.txt`: logs completos de las tres ejecuciones.
- `postretiro-{android,catalogo,participacion}-jacoco.xml`: copias de reportes nuevos.
- `postretiro-junit/`: copias de XML JUnit actuales por módulo.
- HTML/XML originales (generados): `app/build/reports/jacoco/jacocoDebugUnitTestReport/`
  y `backend/{catalogo-service,participacion-service}/build/reports/jacoco/test/`.

## APK y firma verificadas en esta etapa

| Identificación | Valor |
|---|---|
| Archivo | `app/build/outputs/apk/release/app-release.apk` |
| Tamaño | 9 749 521 bytes |
| SHA-256 inicial / final / APK extraída del emulador | `f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e` |
| Paquete / versión | `com.example.appcimuc` / 1.0 (1), sin cambios |
| Procedencia | Fuentes posteriores al retiro documentado; HEAD `2defad0` más cambios locales conservados |
| Firma | **Verifies**, 1 firmante, esquema **v2**, RSA 2048 |
| Certificado SHA-256 | `68d065303cab3bbfdba5771bed728f56d305ee632233d7811513c1eaf904ee5a` |

Comando ejecutado: `build-tools/36.0.0/apksigner.bat verify --verbose --print-certs
app/build/outputs/apk/release/app-release.apk`. Salida 0; `postretiro-firma.txt`.
Certificado igual al acreditado en 4.7, ahora verificado de nuevo para este binario.
v1/v3/v4 no presentes; v2 verifica para minSdk 24. No se leyeron ni imprimieron credenciales.

El hash coincide con `Retiro-bibliografia.md`. No hubo cambios nuevos de código, por lo que
no se recompiló release; las tareas de pruebas solo reconstruyeron debug y clases backend.
`adb install -r` Success sin desinstalar/borrar datos. Se extrajo `base.apk` instalado y se
calculó su SHA-256: coincide exactamente; no se atribuye el recorrido a otra APK.
`am start -W`: Status ok, 1407 ms.

## CRUD ejecutado desde esa release

Entorno: AVD aislado existente `Cierre_release_20261130`, Android 17/API 37,
`emulator-5556`, 1080×2424, sin snapshots. Interacción ADB/uiautomator; no prueba humana
independiente ni prueba en teléfono físico.

Inicialmente: sin emuladores activos, 8081/8082 libres y ambos PostgreSQL healthy.
Se iniciaron solo los JAR existentes propios: Catálogo PID **27316**, Participación **14104**.
Configuración de entorno desde `.env` ignorado, sin publicar secretos; Participación conectado
exclusivamente a **appcimuc_participacion_test**. Total inicial SQL y GET: 0.
No se reiniciaron contenedores ni se modificó la base principal de solicitudes.

Fixture propia (`postretiro-contexto.json`):

- Marcador/nombre **PR30C91B**, proyecto `proy-energia`.
- Correo `pr30c91b@example.test`, institución `DemoUC`, motivación `PruebaPR30C91B`.
- UUID generado y mostrado por UI: **7f6cdf84-b3bd-47fc-9fb5-9f480e60766b**.
- Todas las escrituras ocurrieron mediante botones de la app; GET/SQL solo se usaron para
  observar/contrastar. No hubo POST/PUT/PATCH/DELETE por fuera de la UI para preparar resultados.

| Paso UI release | Resultado observado | Contraste / evidencia |
|---|---|---|
| Crear | Confirmación de backend local y UUID; PENDIENTE v0 | `postretiro-13-preparado`, `14-envio`; `postretiro-get-creada.json` y `postretiro-sql-creada.txt`: todos los campos coinciden. |
| Listar | 1 solicitud, marcador y UUID propios | `postretiro-16-listado`, mismo UUID que GET/SQL. |
| Consultar | Proyecto, cuatro campos, fechas y estado v0 | `postretiro-17-detalle`; GET de creación y SQL v0. |
| Editar | Cambiar nombre a **PR30C91Bedit**, guardar → confirmación, PENDIENTE v1 | `postretiro-21-editada`; `postretiro-get-editada.json` y `postretiro-sql-editada.txt`. |
| Cancelar | Diálogo Confirmar; CANCELADA v2, campos deshabilitados | `postretiro-22-confirmar-cancelacion`, `23-cancelada`; GET/SQL cancelada v2. |
| Eliminar | Diálogo Confirmar; confirmación y lista 0 | `postretiro-24-confirmar-eliminacion`, `25-eliminada`; GET por UUID **404**, SQL por UUID/marcador **0 filas**, total **0**. |

GET y SQL conservan correo, institución, motivación, proyecto y UUID entre edición y
cancelación; se contrastaron los archivos y los campos conservados automáticamente.
Las capturas de creación/edición/cancelación/eliminación fueron inspeccionadas junto al XML.
Los volcados y PNG son secuenciales, no atómicos.

Cupos intactos: GET `proy-energia` antes/después **2**; tablas SQL de proyectos antes/después
idénticas (energía 2, mezclas 1, reciclaje 0). Archivos
`postretiro-cupos-{inicial,final}.json`, `postretiro-sql-cupos-{inicial,final}.txt`.
No se enviaron correos ni solicitudes a CIM UC: backend académico local con datos ficticios.

## Limpieza, restauración y alcance

- Se canceló y eliminó **solo el UUID propio anterior desde release**. GET 404 y SQL final
  por UUID/marcador sin filas; total vuelve de 0 a 0. Evidencias `postretiro-get-eliminada.txt`,
  `postretiro-sql-final.txt`, `postretiro-lista-final.json`. Sin borrado masivo.
- Eliminados solo temporales propios `/sdcard/cierre-release.{xml,png}`; evidencias conservadas.
- Sin cambios en red/rotación/fuente; red final avión 0, wifi 1, datos 1.
- Detenidas solo JVM propias 27316/14104; emulador cerrado sin guardar snapshot.
  Comprobación posterior: `adb devices` vacío, 8081/8082 sin listeners;
  ambos PostgreSQL siguen healthy. Registro `postretiro-restauracion.txt`.
- No se reprodujeron defectos; no se corrigió ni añadió funcionalidad. Las doce eliminaciones
  existentes son las autorizadas del retiro, no eliminaciones nuevas de esta etapa.
- Cobertura JVM debug no es cobertura de pantallas ni del binario release. Se acredita este
  CRUD sobre el binario identificado, no escenarios de concurrencia, paginación múltiple,
  carga, hardware o todos los recorridos visuales.
- Error/reintento, SAF y confirmaciones simuladas no se repitieron en esta etapa; los resultados
  previos conservan su APK y fecha. No se extrapolan a verificaciones nuevas no ejecutadas.
- Sin nueva API, Trello, commits ni push.

## Defensa y pendientes

Compose → ViewModel → repositorio Retrofit → backend **propio** Participación → PostgreSQL;
UUID/versiones vuelven a UI y se contrastan mediante GET/SQL. Catálogo valida elegibilidad,
no reserva cupos. Este flujo **no cubre el requisito de una API externa mediante Retrofit**.
Ese requisito queda pendiente tras retirar Crossref y no se integra un reemplazo todavía.
También siguen los límites del release local: URL `10.0.2.2`, sin verificación física,
sin minify/R8 y `allowBackup=true` conservados.

Archivos de esta etapa: este informe y evidencias `postretiro-*`, anexos de cierre/retiro,
README, ESTADO de cobertura y DevLog local ignorado. Sin cambios nuevos de código/Gradle.
Revisión final del diff: `git diff --check` sin errores, solo avisos LF→CRLF; ninguna
eliminación inesperada. Las doce eliminaciones coinciden con el estado inicial del retiro.
Commit sugerido, no realizado: `docs(test): acredita cobertura y CRUD release postretiro; registra API externa pendiente`.
