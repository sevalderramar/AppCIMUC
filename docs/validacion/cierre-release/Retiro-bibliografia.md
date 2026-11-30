# Retiro autorizado de bibliografía externa — 2026-11-30

**Actualización posterior:** las limitaciones de verificación registradas aquí corresponden al
momento del retiro. Pruebas restantes, cobertura/umbrales, firma y CRUD de esta misma APK se
ejecutaron después y constan en [Postretiro-verificacion.md](Postretiro-verificacion.md).
El requisito de API externa mediante Retrofit sigue pendiente; el backend propio no lo sustituye.

## Realizado

El usuario pidió eliminar la sección y actualizar los README; ante la aclaración de alcance
eligió explícitamente **«Retirar funcionalidad completa»**, incluyendo acceso, pantalla y código
específico. Esa autorización permite las eliminaciones enumeradas aquí. No se retiraron
contacto, postulaciones, gestión de solicitudes, aportes ni SAF.

Cambios puntuales:

- `ui/ExplorarScreen.kt`: retirados botón y callback de bibliografía.
- `ui/navigation/AppNavHost.kt`: retirados imports, enlace y destino de navegación.
- `ui/navigation/Routes.kt`: retirada constante de la ruta.
- `app/build.gradle.kts`: retirada solo la exclusión de la pantalla que ya no existe.
  Sin cambios de versiones, dependencias, firma, URL, paquete ni umbral de cobertura.
- `README.md`: retirada la sección 4.4 y las descripciones de funcionalidad activa, arquitectura
  y endpoints externos; ajustados requisitos y límites. Métricas antiguas marcadas históricas.
  Se conservaron los cambios previos del usuario no relacionados con el retiro.
- Revisados los otros README del repositorio: no describen la funcionalidad Crossref como activa;
  no se modificaron documentos de backend o SAF sin necesidad.
- Anexos en DevLog local, `../cobertura/ESTADO.md` e `Informe.md`, sin reemplazar evidencias.

### Eliminaciones esperadas y autorizadas

Bajo `app/src/main/java/com/example/appcimuc/`:

1. `model/PublicacionExterna.kt`
2. `repository/BibliografiaRepository.kt`
3. `repository/AperturaDoi.kt`
4. `viewmodel/BibliografiaViewModel.kt`
5. `viewmodel/BibliografiaUiState.kt`
6. `viewmodel/BibliografiaTextos.kt`
7. `ui/BibliografiaScreen.kt`

Bajo `app/src/test/java/com/example/appcimuc/`:

1. `repository/BibliografiaRepositoryTest.kt`
2. `repository/AperturaDoiTest.kt`
3. `viewmodel/BibliografiaViewModelTest.kt`
4. `viewmodel/BibliografiaTextosTest.kt`
5. `ui/BibliografiaEnlaceTest.kt`

Solo código/pruebas exclusivos del flujo retirado. Retrofit/Gson siguen siendo necesarios
para solicitudes remotas y se conservan. Las menciones a referencias bibliográficas en los
campos de aporte son ejemplos de texto libre, no integración Crossref, y se conservaron.

## Nueva APK

Fue necesario reconstruir porque cambiaron las fuentes. Antes se conservó una copia íntegra
de la APK anterior, sin sobrescribir respaldos diferentes:

`%LOCALAPPDATA%/Temp/opencode/cierre-release-20261130/app-release-con-bibliografia-3446bbb7.apk`

SHA-256 anterior: `3446bbb77edcac5854a46b1c229510cf19cf7003726d54b7a2bdc5b23adfd9e0`.

| Identificación | Nueva release sin bibliografía |
|---|---|
| Ruta | `app/build/outputs/apk/release/app-release.apk` |
| Tamaño | 9 749 521 bytes |
| SHA-256 | `f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e` |
| Paquete / versión | `com.example.appcimuc` / 1.0 (1), sin cambios |
| URL local | `http://10.0.2.2:8082/` |
| Procedencia | HEAD `2defad0` más cambios locales de retiro descritos; sin commit nuevo |

La APK con hash `3446…` corresponde al cierre previo, **no a las fuentes posteriores al retiro**.

## Comprobado realmente

Comando desde la raíz:

```powershell
.\gradlew.bat :app:assembleRelease :app:compileDebugUnitTestKotlin `
  -PparticipacionReleaseUrl=http://10.0.2.2:8082/ --offline --console=plain
```

**BUILD SUCCESSFUL**, 20 s, 70 tareas: 16 ejecutadas / 54 al día. Compiló Kotlin release,
debug y pruebas debug restantes. `assembleRelease` ejecutó sus tareas `lintVital*`.
Log: [`retiro-build.txt`](retiro-build.txt).
**No se ejecutaron tests, medición JaCoCo ni una nueva auditoría/lint completo.**
No se atribuyen resultados JVM anteriores ni porcentajes históricos a esta revisión.

Verificación específica del retiro:

- Búsqueda en fuentes `app/src`: sin clases, ruta, callback, helpers o hosts de Crossref/DOI.
- Inspección dirigida de `classes*.dex` de la APK: 0 referencias a `BibliografiaScreen`,
  `BibliografiaViewModel`, `ConexionCrossref`, `PublicacionExterna`, `api.crossref.org`, `doi.org`.
  No fue una nueva auditoría de secretos/firma.
- AVD aislado ya creado `Cierre_release_20261130`, Android 17, `emulator-5556`, sin snapshots.
  `adb install -r`: **Success**, sin desinstalar ni borrar datos.
  `am start -W`: **Status ok**, arranque 1058 ms.

| Comprobación UI en nueva release | Evidencias y resultado |
|---|---|
| Inicio | `retiro-02-inicio`: pantalla principal abre. |
| Explorar sin acceso externo | `retiro-03-explorar`: no aparece el botón retirado; 3 proyectos y filtros conservados. PNG inspeccionada. |
| Pestañas | `retiro-04-capacidades`: 2 resultados; `retiro-05-integrantes`: 2 resultados; `retiro-06-proyectos`: 3 resultados. |
| Filtro y navegación | `retiro-07-filtro`: Procesos → 1 resultado; abre Eficiencia de procesos; `retiro-08-acciones`: acciones existentes conservadas. |
| Contacto | `retiro-09-contacto`: formulario y aviso de demostración; volver retorna al proyecto (`retiro-10-retorno`). |
| Postulación / aporte | `retiro-11-postulacion` y `retiro-13-aporte`: hojas existentes abren con campos y avisos; cerradas sin completar ni enviar. |

Interacción ADB/uiautomator, no prueba humana independiente. No se repitió el CRUD anterior:
ese resultado pertenece a la APK anterior. El retiro no cambió su código, pero no se declara
una ejecución completa del CRUD sobre la APK nueva.

### Incidencia de preparación

El primer intento llegó cuando Android todavía arrancaba: instalación «device is still
booting», arranque no disponible y sin XML. `retiro-01-inicio.png` es una captura de ese
intento, **no prueba de inicio de AppCIMUC**. Se conservó; después de `sys.boot_completed=1`
la instalación/arranque anteriores fueron correctos. No se usó wipe ni desinstalación.

## Conservación, restauración y límites

- No se iniciaron/detuvieron backends ni contenedores durante el retiro; no se generaron registros.
- No se cambiaron red, rotación, fuente ni preferencias persistentes. Solo filtro temporal de UI.
- Eliminados exclusivamente los temporales propios `/sdcard/cierre-release.xml` y
  `/sdcard/cierre-release.png`; emulador aislado cerrado sin guardar snapshot.
- Control final: `adb devices` vacío; 8081/8082 sin listeners; ambos PostgreSQL healthy.
  Hashes nuevo y respaldado comprobados nuevamente, sin variaciones.
- `git diff --check` sin errores (avisos LF→CRLF); revisado el diff: las doce eliminaciones
  de archivos coinciden exactamente con la lista autorizada, sin eliminaciones inesperadas.
- Evidencias de 4.4, 4.5, 4.6, 4.7 y cierre previo conservadas, incluso el DOI pendiente.
  **Ese DOI no fue aprobado: dejó de pertenecer al nuevo alcance.**
- No se acredita cobertura actual ni cierre funcional integral de la APK nueva. Si se requiere
  acreditar el CRUD sobre este binario, es una comprobación posterior; no se sustituyen pruebas
  con supuestos.
- Difusión en teléfono físico sigue fuera de alcance: release usa host local del emulador.

Defensa oral: Explorar ahora solo usa catálogo/filtros locales y navega a proyectos,
capacidades e integrantes. La única integración HTTP funcional restante es la gestión de
solicitudes por Participación; contacto/aporte siguen simulados y SAF sigue siendo local.

Sin Trello, commits ni push.
Mensaje sugerido: `refactor(android): retira bibliografia externa y actualiza documentacion`.
