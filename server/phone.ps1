# Run Nirva on your phone over USB, using your own Sarvam + Bedrock keys (server/.env).
#   1. Phone: Developer options -> USB debugging on; plug it in and tap "Allow".
#   2. From the repo:  powershell -ExecutionPolicy Bypass -File server\phone.ps1
#      Add -Install the first time (or after a new build) to put the app on the phone.
# Keep this window open while you use Nirva; the phone must stay plugged in.
param([switch]$Install, [int]$Port = 8788)

$ErrorActionPreference = 'Stop'
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if (-not (Test-Path $adb)) { $adb = Join-Path $HOME 'Android\Sdk\platform-tools\adb.exe' }
if (-not (Test-Path $adb)) { throw "adb not found. Install Android platform-tools." }
if (-not (Test-Path "$PSScriptRoot\.env")) { throw "server\.env is missing (SARVAM_API_KEY, AWS_BEARER_TOKEN_BEDROCK)." }

$phones = & $adb devices | Select-String '\tdevice$' | Where-Object { $_ -notmatch '^emulator-' }
if (-not $phones) { throw "No phone found. Plug it in, turn on USB debugging and tap Allow on the phone." }
$serial = ($phones[0].Line -split "`t")[0]
"Phone: $serial"

if ($Install) {
    $apk = Join-Path $PSScriptRoot '..\android\app\build\outputs\apk\debug\app-debug.apk'
    if (-not (Test-Path $apk)) { throw "Build first: cd android; .\gradlew.bat assembleDebug" }
    & $adb -s $serial install -r $apk
}

# The app calls 127.0.0.1:8787 on the phone; carry that over USB to this laptop's server.
& $adb -s $serial reverse tcp:8787 tcp:$Port | Out-Null
"USB link ready (phone 8787 -> laptop $Port). Starting the server; press Ctrl+C to stop."
Set-Location $PSScriptRoot
$env:PORT = "$Port"
node --env-file=.env dev-server.mjs
