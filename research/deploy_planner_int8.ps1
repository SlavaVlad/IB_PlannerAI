$ErrorActionPreference = 'Stop'
$adb = 'F:\Android\SDK\platform-tools\adb.exe'
$serial = '9413e1e2'
$package = 'com.npu.ibojevplanner'
& $adb -s $serial install -r (Join-Path $PSScriptRoot '..\app\build\outputs\apk\debug\app-debug.apk')
if ($LASTEXITCODE -ne 0) { throw 'APK install failed' }
& $adb -s $serial shell run-as $package mkdir -p files/openjev
& $adb -s $serial push (Join-Path $PSScriptRoot 'results\android\tokenizer.json') /data/local/tmp/openjev-nli-512/tokenizer.json
& $adb -s $serial shell "run-as $package sh -c 'cat /data/local/tmp/openjev-nli-512/model-int8.tflite > files/openjev/model-int8-512.tflite'"
if ($LASTEXITCODE -ne 0) { throw 'Private model staging failed' }
& $adb -s $serial shell "run-as $package sh -c 'cat /data/local/tmp/openjev-nli-512/tokenizer.json > files/openjev/tokenizer.json'"
if ($LASTEXITCODE -ne 0) { throw 'Private tokenizer staging failed' }
& $adb -s $serial shell run-as $package sha256sum files/openjev/model-int8-512.tflite files/openjev/tokenizer.json
