param([string]$Raiz = "C:\Users\sebyv\Desktop\AppCIMUC")
Set-Location $Raiz
docker compose --env-file backend/.env -f backend/compose.yaml up -d --wait

function Iniciar($cmd) {
  $b = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($cmd))
  Start-Process powershell -ArgumentList '-NoExit','-EncodedCommand',$b
}

$catalogo = @'
Set-Location '__RAIZ__'
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:CATALOGO_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.CATALOGO_DB_PORT)/$($c.POSTGRES_DB)"
$env:CATALOGO_DB_USER = $c.CATALOGO_DB_USER
$env:CATALOGO_DB_PASSWORD = $c.CATALOGO_DB_PASSWORD
.\backend\catalogo-service\gradlew.bat -p backend/catalogo-service bootRun --console=plain
'@
$participacion = @'
Set-Location '__RAIZ__'
$c = ConvertFrom-StringData (Get-Content backend/.env -Raw -Encoding UTF8)
$env:PARTICIPACION_DB_URL = "jdbc:postgresql://127.0.0.1:$($c.PARTICIPACION_DB_PORT)/$($c.PARTICIPACION_DB_NAME)"
$env:PARTICIPACION_DB_USER = $c.PARTICIPACION_DB_USER
$env:PARTICIPACION_DB_PASSWORD = $c.PARTICIPACION_DB_PASSWORD
$env:CATALOGO_BASE_URL = $c.CATALOGO_BASE_URL
.\backend\participacion-service\gradlew.bat -p backend/participacion-service bootRun --console=plain
'@

Iniciar $catalogo.Replace('__RAIZ__', $Raiz)
Iniciar $participacion.Replace('__RAIZ__', $Raiz)