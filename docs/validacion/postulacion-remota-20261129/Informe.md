# Etapa 4.2 — verificación Android → Participación real (2026-11-29)

## Alcance y resultado

Verificación de la integración existente, **sin reconstruirla ni corregir producción**.
Solo postulación envía POST; contacto y aporte/SAF siguen simulados. Sin correos, aceptación
institucional, incorporación al equipo ni reserva de cupos. Datos exclusivamente ficticios.

Se crearon desde el formulario Android dos registros propios: uno para fallo/reintento y otro
para observar el bloqueo durante el envío. Ambos se verificaron por GET/SQL y se limpiaron
por sus UUID mediante cancelar y eliminar. **No hubo reinicio de bases ni borrado de archivos,
bases, volúmenes o solicitudes anteriores.** No se ejecutaron commits ni push.

## APK, pruebas reutilizadas y entorno

- `gradlew.bat :app:assembleDebug --console=plain`: BUILD SUCCESSFUL, **37 tareas UP-TO-DATE**,
  2 s. No fue necesario recompilar. APK: `app/build/outputs/apk/debug/app-debug.apk`.
- SHA-256 APK: `E32E5CA60F8A03B2F40496F9F4EFDCA3A1F20B18DC4360A53D9A4BEEB48383C5`.
  Instalación `adb -s emulator-5554 install -r ...`: Success, sin desinstalar ni borrar datos.
- Reutilizados resultados del mismo código: **13 pruebas Android JVM** (6 repositorio y 7 VM)
  y **21 MVC de Participación**, cero fallos/errores/omitidas. No se volvieron a ejecutar.
  Metadatos copiados a `pruebas-reutilizadas.json`; XML originales en los directorios build/test-results.
  Lint anterior: 0 errores/9 advertencias, sin afirmar una nueva ejecución.
- Emulador existente **Pixel_8, Android 17**, 1080×2400, fuente original 0.85. Estaba apagado:
  se inició normalmente, sin wipe. Interacción controlada con ADB sobre la UI, no ensayo humano independiente.
- Ambos PostgreSQL ya estaban healthy; no se reiniciaron. Catálogo/Participación estaban detenidos:
  se iniciaron únicamente sus JAR existentes. Catálogo quedó PID **28752**, Participación PID **33384**.
- Participación se conectó a **appcimuc_participacion_test**, base exclusiva de pruebas.
  Conteo inicial 0. No se usó la base principal para el CRUD destructivo.
- JAR Participación SHA-256: `6D47BFCBD473F13B9E2155A91549072F00D46091085A6C0571DCBE470539ED36`.

## Conexión y arranque

Android debug usa **http://10.0.2.2:8082/** (`-PparticipacionBaseUrl=...` si se necesita otro
puerto local). El backend **sigue escuchando en 127.0.0.1:8082**, Catálogo en 127.0.0.1:8081.
`acceso-emulador.txt`: GET desde el emulador por `toybox nc` devolvió HTTP 200. Esto acreditó
acceso de red, no un POST desde Android; esos POST se probaron después desde el formulario.
No se abrió firewall ni se expusieron servicios públicamente.

La excepción HTTP está solo en `app/src/debug/`: dominios 10.0.2.2 y 127.0.0.1, con base-config
que deniega cleartext. Se conserva la revisión anterior del manifiesto release sin ese recurso;
la URL de backend release está vacía. No se modificó release para estas pruebas.

Para reproducir el arranque, desde raíz y **solo si los puertos están libres**, en dos terminales:

```powershell
# Terminal Catálogo: utiliza su base existente sin reiniciarla.
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.CATALOGO_DB_PORT)/$($c.POSTGRES_DB)"
$env:CATALOGO_DB_USER = $c.CATALOGO_DB_USER
$env:CATALOGO_DB_PASSWORD = $c.CATALOGO_DB_PASSWORD
java -jar backend/catalogo-service/build/libs/catalogo-service-0.0.1-SNAPSHOT.jar
```

```powershell
# Terminal Participación: esta verificación usa la base exclusiva *_test.
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:PARTICIPACION_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.PARTICIPACION_DB_PORT)/$($c.PARTICIPACION_TEST_DB_NAME)"
$env:PARTICIPACION_DB_USER = $c.PARTICIPACION_DB_USER
$env:PARTICIPACION_DB_PASSWORD = $c.PARTICIPACION_DB_PASSWORD
$env:CATALOGO_BASE_URL = 'http://127.0.0.1:8081'
java -jar backend/participacion-service/build/libs/participacion-service-0.0.1-SNAPSHOT.jar
```

Los secretos permanecen en `.env` ignorado; no se copiaron a este informe. Los arranques se
realizaron con Start-Process y logs en build/ (ignorados), usando estas mismas variables.
No iniciar dos procesos sobre 8082 ni usar el ejecutor de 4.1 que reinicia el contenedor:
**en este recorrido no hace falta reiniciar PostgreSQL**.

## Fallo controlado y reintento manual

Formulario: `proy-energia`; nombre **EP42644E682B**; correo **ep42@example.test**;
institución **DemoUC**; motivación **PruebaEP42644E682B** (`contexto.json`).

1. Se prepararon esos cuatro campos en Android. `01-formulario-preparado` conserva XML/PNG.
2. Se detuvo únicamente la JVM propia de Participación, comprobando PID/comando/puerto;
   no Catálogo ni ninguna base. Tocar Enviar mostró el error de conexión y conservó los cuatro
   valores. Evidencia `02-error-conexion` y `03-error-antes-reintento` (captura inspeccionada).
3. La pantalla advirtió: **no se sabe si el servidor guardó; reintentar podría duplicar**.
   En este caso específico, SQL confirmó 0 filas (`sql-tras-fallo.txt`); no se generaliza esa
   observación a timeouts ni a una desconexión posterior al commit.
4. Se restauró Participación con la misma configuración. Tras esperar, GET seguía con 0 filas
   antes de pulsar Reintentar (`get-antes-reintento.json`), sin envío automático al reconectar.
5. El usuario de prueba pulsó Reintentar en el formulario conservado. Apareció confirmación
   de backend académico local e ID **24235cc8-a79f-4718-89e1-594f56b82188**.

Incidencia del helper: un primer arrastre terminó cerrando la hoja, por lo que se repitió
una sola vez la preparación/fallo antes del reintento observado. No se atribuye eso a un defecto
de producción ni se oculta como recorrido continuo. Antes de repetir había 0 filas.

La demora temporal del emulador (1000 ms configurados) no ralentizó suficientemente el alias
local: GET de control ~576 ms. Se restauró a **0 ms** antes del control concluyente. La captura
`04-enviando-bloqueado`, pese al nombre del intento, **ya muestra éxito**, no acredita el estado
pendiente; se conserva sin renombrarla. Los archivos de red originales/restaurados confirman
latencia 0 y velocidades ilimitadas, como al inicio.

## Estado enviando, bloqueo y confirmación posterior

Se usó un segundo marcador **EP42644E682BB**, motivación **PruebaEP42644E682BB**,
con el mismo proyecto/correo/institución (`contexto-control-bloqueo.json`).

Para hacer observable el envío real sin cambiar backend/Android, una transacción separada
en **la base exclusiva de pruebas** adquirió `LOCK TABLE solicitud IN SHARE MODE` durante
ocho segundos y luego COMMIT. No cambió filas. El INSERT del servicio esperó ese bloqueo;
los SELECT siguieron disponibles. El primer intento de captura perdió la ventana de ocho
segundos entre comandos separados. El control concluyente coordinó SQL y taps en una sola
ejecución, comprobando primero que el lock estaba adquirido.

- Se tocó Enviar, se desplazó hasta el botón, se pulsó otras dos veces y se tocó X.
- `05-pendiente.png`, `06-pendiente-tras-pulsaciones.png` (inspeccionada) y `05-control-bloqueo.xml`:
  **«Enviando…» visible; cuatro EditText deshabilitados; botón y X deshabilitados**.
  Los nodos hijos de texto/icono pueden tener enabled=true; los controles padres tienen
  **enabled=false**, como resume `estado-enviando.json`.
- La hoja permaneció abierta tras las pulsaciones. No había confirmación prematura.
  SQL simultáneo: 1 fila anterior, **0 filas visibles para el marcador B** (`sql-durante-envio-b.txt`).
- Al liberar la transacción apareció la confirmación y el ID
  **43b3335e-1e75-4b1a-9b72-f45a7c8ad1a8** (`07-confirmacion-b.xml/.png`).
  Solo hubo una fila por marcador, pese a las pulsaciones (`sql-registros-verificados.txt`).

El camino de éxito del repositorio de esta APK exige **201 + Location + DTO válido**
(UUID, proyecto/campos, PENDIENTE, fechas y versión 0); las pruebas de contrato reutilizadas
rechazan otros códigos y respuestas incompletas. La confirmación observada usa el ID devuelto,
no un ID inventado en UI. No se realizó captura de paquetes ni se atribuyen códigos a un log
HTTP inexistente: la condición de 201 se establece por ese código probado y la ruta de éxito.

## Correspondencia GET/SQL y cupos

Se consultó cada UUID mostrado en Android por GET y por SQL directo, antes de limpiar:

| ID | Marcador/nombre | Proyecto | Estado / versión inicial |
|---|---|---|---|
| 24235cc8-a79f-4718-89e1-594f56b82188 | EP42644E682B | proy-energia | PENDIENTE / 0 |
| 43b3335e-1e75-4b1a-9b72-f45a7c8ad1a8 | EP42644E682BB | proy-energia | PENDIENTE / 0 |

Los cuatro campos coincidieron exactamente con los preparados en Android. Se conservaron
respuestas en `registro-1-get.json`, `registro-1-sql.json`, `registro-2-get.json` y
`registro-2-sql.json`; solo datos ficticios de esta ejecución.

```powershell
Invoke-RestMethod 'http://127.0.0.1:8082/api/v1/solicitudes/24235cc8-a79f-4718-89e1-594f56b82188'
docker compose --env-file backend/.env -f backend/compose.yaml exec -T participacion-postgres psql -U participacion_local -d appcimuc_participacion_test -c "SELECT id,proyecto_id,nombre,correo,institucion,motivacion,estado,version FROM solicitud WHERE id='24235cc8-a79f-4718-89e1-594f56b82188';"
```

Esos GET ahora devuelven 404 porque los registros fueron limpiados. Catálogo respondía
**cuposDisponibles=2, aceptaPostulaciones=true** antes y después: no se descontaron cupos
(`catalogo-tras-registro.json`, `catalogo-final.json`).

## Limpieza y estado final

Antes de limpiar se volvió a comprobar **ID + marcador + motivación + proyecto + estado/versión**.
Solo para los dos UUID anteriores: PATCH estado CANCELADA/version=0 → versión 1; DELETE con
version=1 → **204**; GET posterior → **404**. `limpieza.json` y los dos errores JSON guardan
esos resultados. No se usaron DELETE generales, SQL DELETE, truncate ni limpieza por correo.

GET final y SQL final: **0 solicitudes**, igual que al inicio; 0 UUID propios restantes.
No había solicitudes anteriores en esa base. Catálogo y Participación quedan disponibles en
loopback, los dos PostgreSQL healthy y con sus mismos StartedAt (`infra-final.txt`). La hoja
se cerró con Entendido y la red del emulador volvió a su estado original.

## Límites y cierre

- Revisión estática durante la publicación: el ejecutor HTTP de 4.1 (`VerificarFlujoLocal.ps1`)
  exige exactamente dos propiedades en los errores; rechazaría el 400 ampliado con `campos`.
  Queda pendiente adaptar ese verificador. No se reejecutó con el contrato ampliado ni se
  modificó lógica para publicar; sus resultados históricos no acreditan esa compatibilidad.

- Solo se verificó creación desde Android; consultar/cancelar/eliminar se usaron **externamente
  para comprobar/limpiar**, no se añadieron esas operaciones a la interfaz Android.
- El fallo provocado fue conexión rechazada al detener la JVM propia, **no un timeout real
  tras commit**. Timeout/400/422/503 siguen teniendo pruebas JVM; no se forzaron todos en la UI.
- El detalle opcional `campos` del 400 fue autorizado y probado en los 21 casos MVC disponibles;
  su mapeo a campos del formulario está en las pruebas Android reutilizadas. No se saltó la
  validación local para forzar un 400 de campo en este recorrido nativo.
- Bloquear pulsaciones simultáneas no aporta idempotencia. Una respuesta perdida o un nuevo
  intento manual podría duplicar; no se promete lo contrario. No se probó muerte del proceso
  Android durante una petición en curso ni se conservaron borradores personales en DataStore.
- No se repitieron auditorías, matriz anterior, pruebas de SAF ni pruebas antiguas del buscador.
  **No se midió ni se declara cobertura del 80%.**
- Sin defectos de producción reproducidos que justificaran cambiar lógica. En esta reanudación
  solo se añadieron evidencias/documentación; código existente y cambios locales conservados.
