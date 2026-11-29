# Etapa 4.3 — CRUD de solicitudes desde Android

## Alcance

Solo gestión Android del contrato existente de Participación. El POST de 4.2 se conserva;
contacto y aportes/SAF siguen simulados. Datos ficticios y backend académico local sin
autenticación: no son solicitudes recibidas o aceptadas por CIM UC.

Contrato consultado: [Participación, modelo y HTTP](../../../backend/participacion-service/README.md#modelo-y-contrato-http).
Evidencia de creación/reintento previa: [4.2](../postulacion-remota-20261129/Informe.md).
La autorización de 4.3 es la instrucción del usuario; no se atribuye a guías curriculares ausentes.

## Implementación

- `model/SolicitudRemota.kt`: DTO de edición/cancelación/página y resultado tipado de gestión.
- `repository/ConexionParticipacion.kt`: GET página/detalle, PUT, PATCH y DELETE con `version`.
  Cliente/tiempos/URL locales debug de 4.2 conservados, sin reintentos automáticos.
- `repository/GestionSolicitudesRepository.kt`: códigos esperados 200/204, validación de página
  y DTO, UUID/estado/fechas/versión, correspondencia del ID y resultado de la escritura.
  Mensajes de 400 por campo, 404/409 y error de red/respuesta inválida sin éxito anticipado.
- `viewmodel/SolicitudesViewModel.kt`: estado en memoria, validación reutilizada de postulación,
  un único trabajo en curso, borrador conservado en fallo y consulta obligatoria tras conflicto
  o escritura incierta. La consulta explícita vuelve a cargar el servidor y descarta el borrador.
- `ui/SolicitudesScreen.kt`: lista filtrada por proyecto (20 por página), vacío/reintento manual,
  detalle, edición solo PENDIENTE y confirmaciones para cancelar/eliminar. CANCELADA conserva
  el historial, no permite editar y es el único estado que habilita eliminación física.
- `ui/DetalleProyectoScreen.kt` y `ui/navigation/{Routes,AppNavHost}.kt`: acceso desde el
  proyecto, aun sin cupos; VM ligado a la entrada de gestión. Sin duplicar el POST/formulario.
- Sin cambios de backend, dependencias, versiones, SDK, paquete, contacto o aportes/SAF.

## Compilación y pruebas dirigidas

Desde la raíz:

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug --console=plain
.\gradlew.bat :app:testDebugUnitTest `
  --tests "com.example.appcimuc.repository.GestionSolicitudesRepositoryTest" `
  --tests "com.example.appcimuc.viewmodel.SolicitudesViewModelTest" `
  --tests "com.example.appcimuc.repository.PostulacionesRemotasRepositoryTest" `
  --tests "com.example.appcimuc.viewmodel.ParticipacionRemotaViewModelTest" --console=plain
```

- Compilación/lint: **BUILD SUCCESSFUL**, 33 s, 48 tareas (14 ejecutadas/34 al día).
  Lint **0 errores / 9 advertencias existentes**: versiones, icono y logo sin uso conservado.
- Tests: **BUILD SUCCESSFUL**, 6 s. Gestión repositorio **9**, gestión VM **8**;
  regresión compartida POST repositorio **6**, participación VM **7**. **30** casos,
  cero fallos/errores/omitidos. Metadatos en `pruebas.json`; XML originales en
  `app/build/test-results/testDebugUnitTest/` (build ignorado).
- Nuevos casos: filtro/paginación enviada, página vacía, página/DTO inválidos, GET detalle,
  PUT solo campos editables + versión, PATCH y DELETE con versión, 400/404/409,
  códigos de éxito incorrectos/estado/versión/UUID inválidos, timeout sin reenvío;
  inicio único/reintento manual, validación, bloqueo simultáneo, borrador en fallo,
  recuperación de conflicto, confirmaciones y eliminación incierta.
- Se repitieron solo las clases POST por ampliación de `SolicitudesApi` compartida;
  no se repitieron auditorías, pruebas backend/SQL históricas, SAF ni buscador.
- APK `app/build/outputs/apk/debug/app-debug.apk`, SHA-256
  `75C58B83C8152D67BA61DC3DD8520F768A3034465BF00C4F3222B1983B5D3E7E`.
  `adb -s emulator-5554 install -r ...`: **Success**, sin desinstalar/borrar datos.

## Entorno y fixture controlada

Se reutilizaron el emulador `emulator-5554` y Catálogo PID **28752**, Participación PID **33384**,
en 127.0.0.1:8081/8082; Android usa 10.0.2.2:8082. No se arrancaron/reiniciaron contenedores,
servicios o emulador, no se alteró firewall/red/fuente/orientación y no se usó `localFlowTest`.
El log del PID 33384 confirma conexión a `appcimuc_participacion_test`; SQL de fixture confirma
`current_database()` y la fila propia en esa base exclusiva. No se usó la principal para escrituras.

Para probar las operaciones nuevas sin repetir 4.2, se preparó **una fixture por HTTP POST**, no
desde Android: nombre `EP436D45BAEB98`, correo `ep43@example.test`, institución `Demo43`,
motivación `Prueba ficticia EP436D45BAEB98`, proyecto `proy-energia`.
UUID **23cdcb5f-2dc9-4c09-a76c-9fa8e8779417**, PENDIENTE/v0.
`fixture.json` guarda 201/Location/DTO; `sql-fixture.txt` lo contrasta. La creación nativa
sigue sustentada por 4.2 y regresión JVM; no se atribuye esta fixture a un nuevo POST Android.

## Recorrido nativo de las operaciones nuevas

Interacción automatizada con ADB sobre AppCIMUC, guardando XML/PNG por paso. El helper
temporal verifica ventana enfocada y busca texto visible antes de tocar. Edición mediante
entrada ADB y Ctrl+A; desplazamiento mediante swipe. No es ensayo humano independiente,
ni prueba de teclado táctil, fuente ampliada, horizontal o accesibilidad.

| Paso | Resultado y evidencia |
|---|---|
| Inicio → Eficiencia de procesos → Consultar y gestionar solicitudes | Listado con fixture propia, filtro del proyecto; `01-listado.xml/.png` |
| Consultar solicitud | ID, cuatro campos, estado, fechas y v0; `02-detalle` |
| Cambiar nombre a `EP436D45BAEB98Editada` y Guardar cambios | Confirmación posterior al backend, v1; `03-edicion-confirmada`, `get-tras-editar.json` |
| PUT externo sobre el mismo UUID, cambiando solo institución a `Demo43Concurrente`, versión esperada 1 | Backend v2; `cambio-concurrente-http.json`. Control deliberado de concurrencia, no acción Android |
| Guardar desde Android aún con v1 | Mensaje de conflicto; datos locales conservados y campos/botones de escritura deshabilitados. `04-conflicto` y `05-conflicto-mensaje`; GET aún v2, sin sobrescribir institución (`get-tras-conflicto.json`) |
| Consultar de nuevo | Versión 2 e institución concurrente, campos habilitados; `06-version-actualizada` |
| Cancelar → Volver sin cambios | Sigue PENDIENTE/v2; `07-confirmar-cancelacion`, `get-cancelacion-descartada.json` |
| Cancelar → Confirmar | CANCELADA/v3, edición deshabilitada e historial conservado; `08-cancelada`, `get-cancelada.json`, `sql-cancelada.txt` |
| Eliminar → Volver sin cambios | Fila permanece CANCELADA/v3; `09-confirmar-eliminacion`, `get-eliminacion-descartada.json` |
| Eliminar → Confirmar | Confirmación y listado vacío; `10-eliminada-listado`; GET404 (`get-eliminada-404.json`) y SQL 0 UUID propios (`sql-final.txt`) |

La captura de conflicto `04` está desplazada: el mensaje queda arriba del viewport; `05`
lo muestra tras desplazar al inicio. No se oculta este límite de visibilidad. Se inspeccionaron
visualmente `03`, `05` y `10`. Los nodos hijos de texto pueden tener enabled=true aunque el
botón padre tenga enabled=false; las comprobaciones de bloqueo usan el control padre.

GET inicial/final filtrados: **0 solicitudes**, igual que el conteo SQL total final. Antes de
confirmar el DELETE se cotejaron UUID + marcador/nombre editado + motivación + proyecto +
estado/versión. Solo se eliminó esa fixture desde Android; sin SQL DELETE, truncate, borrado
global, volúmenes nuevos o modificación de solicitudes ajenas. Los GET de este UUID ya devuelven
404; las respuestas previas quedan como evidencia histórica.

## Límites y pendientes

- **Cobertura 80% no acreditada**: no se generó medición. Conteos de tests no son porcentajes.
- Navegación de múltiples páginas con más de 20 filas no ensayada en emulador. El parámetro
  de página, validación de página y eventos de carga/reintento sí tienen pruebas JVM.
- 400/404/timeout y escritura incierta de gestión tienen pruebas JVM; el conflicto de versión
  se ejecutó en UI. No se repitió el fallo de conexión/reintento del POST ya acreditado en 4.2.
- Rotación, proceso muerto durante escritura, IME real y adaptación horizontal/fuente ampliada
  de la pantalla nueva pendientes. No se promete persistencia del borrador ni idempotencia.
- No se adaptó el verificador histórico 4.1 de errores con `campos`: pendiente previo fuera
  del alcance, no bloquea esta integración ni se ejecutó como si estuviera actualizado.
- Sin autenticación: no hay «mis solicitudes» ni aislamiento por usuario. La vista es **por
  proyecto**, solo para entorno académico aislado con datos ficticios. No exponer públicamente.

## Defensa oral

Detalle abre una ruta con proyectoId → VM carga página y detalle → UI emite cambios → VM valida
y toma la versión consultada → repositorio envía el método/DTO del contrato → Participación aplica
reglas y bloqueo optimista → DTO válido actualiza StateFlow → Compose refleja el resultado.
Un 409 nunca sobrescribe: exige consulta manual. Cancelar preserva historial; eliminar exige
CANCELADA, versión actual y confirmación. Solo la respuesta válida confirma éxito.

Sin commits ni push. Mensaje sugerido:
`feat(android): completa gestion CRUD de solicitudes con control de version`.

Diff revisado sin archivos eliminados/renombrados ni eliminaciones inesperadas. La línea
reemplazada del detalle solo amplía su firma con un callback opcional; conserva recursos y
funcionalidades. `git diff --check` sin errores de espacios (avisos locales LF→CRLF).
README y DevLog ampliados sin reemplazar historial. `DevLog.md` sigue ignorado por Git:
actualizado localmente, no se forzó su inclusión ni se cambió `.gitignore`.
