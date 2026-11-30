$ErrorActionPreference = 'Stop'
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
$serial = 'emulator-5556'
$evidencia = $PSScriptRoot
function Adb { & $adb -s $serial @args }
function Ver([string]$nombre) {
    Adb shell uiautomator dump /sdcard/cierre-release.xml | Out-Null
    Adb pull /sdcard/cierre-release.xml "$evidencia/$nombre.xml" | Out-Null
    Adb shell screencap -p /sdcard/cierre-release.png
    Adb pull /sdcard/cierre-release.png "$evidencia/$nombre.png" | Out-Null
    [xml]$script:ui = Get-Content "$evidencia/$nombre.xml" -Raw -Encoding UTF8
    $script:ui.SelectNodes('//node') | Where-Object { $_.text -or $_.'content-desc' -or $_.class -eq 'android.widget.EditText' } |
        ForEach-Object { "$($_.class) | $($_.text) | $($_.'content-desc') | $($_.bounds)" }
}
function Tocar([string]$texto) {
    $n = $script:ui.SelectNodes('//node') | Where-Object { $_.text -eq $texto -or $_.'content-desc' -eq $texto } | Select-Object -First 1
    if (!$n) { throw "No visible: $texto" }
    $b = [regex]::Matches($n.bounds, '\d+') | ForEach-Object { [int]$_.Value }
    Adb shell input tap ([int](($b[0]+$b[2])/2)) ([int](($b[1]+$b[3])/2))
}
function Escribir([string]$texto) {
    # Un proceso por carácter evita perder eventos con Compose en este emulador.
    foreach ($caracter in $texto.ToCharArray()) { Adb shell input text "$caracter" }
}
function Subir { Adb shell input swipe 530 1900 530 650 500 }
function Campo([int]$indice) {
    $n = @($script:ui.SelectNodes('//node[@class="android.widget.EditText"]'))[$indice]
    if (!$n) { throw "Campo no visible: $indice" }
    $b = [regex]::Matches($n.bounds, '\d+') | ForEach-Object { [int]$_.Value }
    Adb shell input tap ([int](($b[0]+$b[2])/2)) ([int](($b[1]+$b[3])/2))
}
