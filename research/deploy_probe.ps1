param([string]$Serial)
$ErrorActionPreference = 'Stop'
$adb = 'F:\Android\SDK\platform-tools\adb.exe'
$research = $PSScriptRoot
$apk = Join-Path $research 'android\build\outputs\apk\debug\OpenJevNliProbe-debug.apk'
$model = Join-Path $research 'results\android\openjev-nli-fp32.tflite'
$tokenizer = Join-Path $research 'results\android\tokenizer.json'
foreach ($file in @($apk, $model, $tokenizer)) {
    if (!(Test-Path $file)) { throw "Missing deployment file: $file" }
}
$deviceArgs = @()
if ($Serial) { $deviceArgs = @('-s', $Serial) }
function Adb {
    & $adb @deviceArgs @args
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $args" }
}
Adb get-state
Adb install -r $apk
$stage = '/data/local/tmp/openjev-nli-probe'
Adb shell mkdir -p $stage
Adb push $model "$stage/model.tflite"
Adb push $tokenizer "$stage/tokenizer.json"
Adb shell run-as dev.tishe.openjev.probe mkdir -p files
Adb shell run-as dev.tishe.openjev.probe cp "$stage/model.tflite" files/openjev-nli-fp32.tflite
Adb shell run-as dev.tishe.openjev.probe cp "$stage/tokenizer.json" files/tokenizer.json
Adb shell rm "$stage/model.tflite" "$stage/tokenizer.json"
Adb shell am start -n dev.tishe.openjev.probe/.ProbeActivity
Write-Host 'Press the verification button on the phone. This is a one-pair JNI smoke test, not full Android equivalence validation.'
