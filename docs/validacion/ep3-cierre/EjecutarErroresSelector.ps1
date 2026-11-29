# Usa el compilador/harness existente, sin dependencias ni edición de producción.
$ErrorActionPreference = 'Stop'
$raiz = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$fuente = Join-Path $raiz 'app/src/main/java/com/example/appcimuc/ui/RespaldoAporteSelector.kt'
$codigo = Get-Content $fuente -Raw -Encoding UTF8
$inicio = $codigo.IndexOf('private fun leerRespaldoLocal(')
if ($inicio -lt 0) { throw 'No se encontró el lector actual; revisar el harness sin alterar producción.' }
$lector = $codigo.Substring($inicio)
$prueba = Get-Content (Join-Path $PSScriptRoot 'SelectorErroresChecks.kt') -Raw -Encoding UTF8
$directorio = Join-Path $env:LOCALAPPDATA ('Temp/opencode/selector-errores-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $directorio | Out-Null
$combinado = Join-Path $directorio 'SelectorErroresChecks.kt'
[IO.File]::WriteAllText($combinado, "$prueba`n$lector", [Text.UTF8Encoding]::new($false))
$sha = [Security.Cryptography.SHA256]::Create()
try {
    $hash = [BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes($lector))).Replace('-', '')
} finally { $sha.Dispose() }
Write-Output "Cuerpo de lector recompilado sin cambios, SHA-256: $hash"
& (Join-Path $raiz 'docs/validacion/preferencias/EjecutarChecks.ps1') -Prueba $combinado -Clase SelectorErroresChecksKt
