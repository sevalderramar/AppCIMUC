# Datos ficticios. No inicia/detiene Catálogo ni borra bases, contenedores o volúmenes.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$servicio = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$backend = Split-Path $servicio -Parent
$config = ConvertFrom-StringData (Get-Content (Join-Path $backend '.env') -Raw -Encoding UTF8)
if ($config.PARTICIPACION_TEST_DB_NAME -ne 'appcimuc_participacion_test') { throw 'Se requiere base exclusiva appcimuc_participacion_test.' }
if (Get-NetTCPConnection -State Listen -LocalPort 8082 -ErrorAction SilentlyContinue) { throw '8082 ocupado: no se detiene otro servicio.' }
if (Get-NetTCPConnection -State Listen -LocalPort 1 -ErrorAction SilentlyContinue) { throw 'Destino de fallo controlado ocupado.' }
$jar = Join-Path $servicio 'build/libs/participacion-service-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path $jar)) { throw 'Ejecutar bootJar primero.' }
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.UseProxy = $false
$http = [System.Net.Http.HttpClient]::new($handler)
$http.Timeout = [TimeSpan]::FromSeconds(5)
$env:PARTICIPACION_DB_USER = $config.PARTICIPACION_DB_USER
$env:PARTICIPACION_DB_PASSWORD = $config.PARTICIPACION_DB_PASSWORD
$env:CATALOGO_BASE_URL = 'http://127.0.0.1:8081'
$pasos = [Collections.Generic.List[object]]::new()
$script:proceso = $null
$script:arranques = 0
$idPropio = $null

function Http([string]$metodo, [string]$ruta, [int]$esperado, $body = $null) {
    $url = if ($ruta.StartsWith('http')) { $ruta } else { "http://127.0.0.1:8082/api/v1$ruta" }
    $req = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($metodo), $url)
    try {
        if ($null -ne $body) { $req.Content = [System.Net.Http.StringContent]::new(($body | ConvertTo-Json -Depth 6 -Compress), [Text.Encoding]::UTF8, 'application/json') }
        $res = $http.SendAsync($req).GetAwaiter().GetResult()
        try {
            $texto = $res.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            $status = [int]$res.StatusCode
            if ($status -ne $esperado) { throw "HTTP $metodo $ruta : $status, esperado $esperado" }
            $json = if ($texto) { $texto | ConvertFrom-Json } else { $null }
            if ($status -ge 400 -and ($null -eq $json.codigo -or @($json.PSObject.Properties).Count -ne 2)) { throw 'Error no uniforme.' }
            return [pscustomobject]@{Status=$status; Datos=$json; Location=[string]$res.Headers.Location}
        } finally { $res.Dispose() }
    } finally { $req.Dispose() }
}
function Registrar([string]$paso, $dato) {
    $pasos.Add([pscustomobject]@{Paso=$paso; Resultado=$dato})
    Write-Output "$paso : $dato"
}
function Arrancar([string]$db) {
    $env:PARTICIPACION_DB_URL = "jdbc:postgresql://127.0.0.1:$($config.PARTICIPACION_DB_PORT)/$db"
    $script:arranques++
    $log = Join-Path $servicio "build/flujo-$($script:arranques)"
    $script:proceso = Start-Process -FilePath (Get-Command java).Source -ArgumentList '-jar', $jar -WorkingDirectory $servicio -RedirectStandardOutput "$log.out.log" -RedirectStandardError "$log.err.log" -PassThru
    $ready = $false
    for ($i=0; $i -lt 40; $i++) {
        $script:proceso.Refresh()
        if ($script:proceso.HasExited) { break }
        try { $null=Http 'GET' '/solicitudes?size=1' 200; $ready=$true; break } catch { Start-Sleep -Milliseconds 250 }
    }
    if (-not $ready) { throw "Servicio no arrancó. Revisar $log.out.log (no publicar secretos)." }
    Registrar "Arranque $db" $script:proceso.Id
}
function DetenerPropio {
    if ($script:proceso) {
        $script:proceso.Refresh()
        if (-not $script:proceso.HasExited) {
            Stop-Process -Id $script:proceso.Id
            $script:proceso.WaitForExit()
        }
    }
}
function IgualPersistencia($antes, $despues) {
    foreach ($campo in @('id','proyectoId','nombre','correo','institucion','motivacion','estado','creadaEn','actualizadaEn','version')) {
        if ([string]$antes.$campo -cne [string]$despues.$campo) { throw "Persistencia: cambió $campo" }
    }
}
function DockerCompose([string[]]$argumentos) {
    & docker compose --env-file (Join-Path $backend '.env') -f (Join-Path $backend 'compose.yaml') @argumentos
    if ($LASTEXITCODE -ne 0) { throw 'Operación Compose fallida.' }
}

try {
    $catAntes=(Http 'GET' 'http://127.0.0.1:8081/api/v1/proyectos/proy-energia' 200).Datos
    if ($catAntes.aceptaPostulaciones -ne $true -or $catAntes.cuposDisponibles -le 0) { throw 'Proyecto ficticio de control no habilitado.' }
    # La base principal recibe solo migración y consulta; CRUD destructivo solo en *_test.
    Arrancar $config.PARTICIPACION_DB_NAME
    DetenerPropio
    Arrancar $config.PARTICIPACION_TEST_DB_NAME
    $inicial=(Http 'GET' '/solicitudes?size=1' 200).Datos.totalElements
    $crear=@{proyectoId='proy-energia'; nombre='Persona ficticia EP4'; correo='ep4@example.test'; institucion='Institución ficticia'; motivacion='Ejercicio académico ficticio'}
    $invalida=$crear.Clone(); $invalida.nombre=' '
    $null=Http 'POST' '/solicitudes' 400 $invalida
    $noElegible=$crear.Clone(); $noElegible.proyectoId='proy-reciclaje'
    $null=Http 'POST' '/solicitudes' 422 $noElegible
    $noElegible.proyectoId='proyecto-ficticio-inexistente'
    $null=Http 'POST' '/solicitudes' 422 $noElegible
    Registrar 'Validación y elegibilidad con Catálogo real' '400, 422, 422'
    $res=Http 'POST' '/solicitudes' 201 $crear
    $s=$res.Datos; $idPropio=[string]$s.id
    if ($res.Location -ne "/api/v1/solicitudes/$idPropio" -or $s.estado -ne 'PENDIENTE' -or $s.version -ne 0) { throw 'Creación incorrecta.' }
    Registrar 'POST' "201; id=$idPropio; version=0"
    $null=Http 'GET' "/solicitudes/$idPropio" 200
    $lista=(Http 'GET' '/solicitudes?proyectoId=proy-energia&page=0&size=2' 200).Datos
    if ($lista.totalElements -lt 1 -or $lista.size -ne 2) { throw 'Página incorrecta.' }
    Registrar 'GET detalle y página' '200, 200'
    $editar=@{nombre='Persona editada ficticia EP4'; correo='ep4@example.test'; institucion='Institución ficticia'; motivacion='Marcador persistencia etapa 4.1'; version=0}
    $editada=(Http 'PUT' "/solicitudes/$idPropio" 200 $editar).Datos
    if ($editada.version -ne 1 -or $editada.proyectoId -ne $s.proyectoId -or $editada.creadaEn -ne $s.creadaEn) { throw 'Edición incorrecta.' }
    $null=Http 'PUT' "/solicitudes/$idPropio" 409 $editar
    $null=Http 'DELETE' "/solicitudes/$idPropio`?version=1" 409
    Registrar 'PUT y conflictos (versión vieja, borrar pendiente)' '200 version=1; 409; 409'
    $pidAntes=$script:proceso.Id
    DetenerPropio
    Arrancar $config.PARTICIPACION_TEST_DB_NAME
    IgualPersistencia $editada (Http 'GET' "/solicitudes/$idPropio" 200).Datos
    Registrar 'Persistencia tras reinicio JVM' "$pidAntes -> $($script:proceso.Id); todos los campos iguales"
    $container=(& docker compose --env-file (Join-Path $backend '.env') -f (Join-Path $backend 'compose.yaml') ps -q participacion-postgres).Trim()
    $antes=(& docker inspect $container --format '{{.Id}} {{.State.StartedAt}}').Trim()
    DockerCompose -argumentos @('restart','participacion-postgres')
    $healthy=$false
    for($i=0;$i -lt 40;$i++) {
        if ((& docker inspect $container --format '{{.State.Health.Status}}') -eq 'healthy') { $healthy=$true; break }
        Start-Sleep -Seconds 1
    }
    if (-not $healthy) { throw 'PostgreSQL no saludable tras reinicio.' }
    IgualPersistencia $editada (Http 'GET' "/solicitudes/$idPropio" 200).Datos
    $despues=(& docker inspect $container --format '{{.Id}} {{.State.StartedAt}}').Trim()
    Registrar 'Persistencia tras reinicio PostgreSQL' "$antes -> $despues; todos los campos iguales"
    # Caída controlada del destino de ESTE cliente; no se detiene Catálogo.
    DetenerPropio
    $env:CATALOGO_BASE_URL='http://127.0.0.1:1'
    Arrancar $config.PARTICIPACION_TEST_DB_NAME
    $null=Http 'POST' '/solicitudes' 503 $crear
    if ((Http 'GET' '/solicitudes?size=1' 200).Datos.totalElements -ne ($inicial+1)) { throw 'Se guardó una solicitud en el fallo 503.' }
    Registrar 'Catálogo inaccesible (destino local cerrado)' '503; sin fila adicional; Catálogo real no detenido'
    DetenerPropio
    $env:CATALOGO_BASE_URL='http://127.0.0.1:8081'
    Arrancar $config.PARTICIPACION_TEST_DB_NAME
    $cancelada=(Http 'PATCH' "/solicitudes/$idPropio/estado" 200 @{estado='CANCELADA'; version=1}).Datos
    if ($cancelada.estado -ne 'CANCELADA' -or $cancelada.version -ne 2) { throw 'Cancelación incorrecta.' }
    $null=Http 'GET' "/solicitudes/$idPropio" 200
    $null=Http 'DELETE' "/solicitudes/$idPropio`?version=1" 409
    $null=Http 'DELETE' "/solicitudes/$idPropio`?version=2" 204
    $null=Http 'GET' "/solicitudes/$idPropio" 404
    if ((Http 'GET' '/solicitudes?size=1' 200).Datos.totalElements -ne $inicial) { throw 'El conteo final difiere del inicial.' }
    $catDespues=(Http 'GET' 'http://127.0.0.1:8081/api/v1/proyectos/proy-energia' 200).Datos
    if ($catDespues.cuposDisponibles -ne $catAntes.cuposDisponibles) { throw 'Cupos de Catálogo cambiaron.' }
    Registrar 'PATCH conserva historial y DELETE físico' '200 version=2; GET 200; DELETE viejo 409; DELETE 204; GET 404'
    Registrar 'Conteo final y cupos' "$inicial solicitudes como al inicio; cupos de Catálogo sin cambios"
    DetenerPropio
    Registrar 'Cierre JVM propia de verificación' "PID $($script:proceso.Id) detenido; bases y volumen conservados"
    $pasos | ConvertTo-Json -Depth 6 | Set-Content -Encoding UTF8 (Join-Path $servicio 'build/flujo-real.json')
} catch {
    $pasos | ConvertTo-Json -Depth 6 | Set-Content -Encoding UTF8 (Join-Path $servicio 'build/flujo-real-parcial.json')
    Write-Warning "Verificación incompleta; conservar avance. ID ficticio propio: $idPropio"
    throw
} finally { DetenerPropio; $http.Dispose(); $handler.Dispose() }
