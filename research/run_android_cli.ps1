$ErrorActionPreference = 'Stop'
$adb = 'F:\Android\SDK\platform-tools\adb.exe'
$serial = '9413e1e2'
$out = Join-Path $PSScriptRoot 'results\android'
$remote = '/data/local/tmp/openjev-nli-probe'
function Adb {
    & $adb -s $serial @args
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $args" }
}
Adb shell mkdir -p $remote
Adb push (Join-Path $out 'classification_main') "$remote/classification_main"
Adb push (Join-Path $out 'nli_validation_main') "$remote/nli_validation_main"
Adb push (Join-Path $out 'openjev-nli-fp32.tflite') "$remote/model.tflite"
Adb push (Join-Path $out 'tokenizer.json') "$remote/tokenizer.json"
& 'C:\Program Files\WSL\wsl.exe' -d OpenJevResearch -u root -- cp /root/openjev-research/results/nli-pairs.txt /mnt/f/Android/Projects/research/results/android/nli-pairs.txt
if ($LASTEXITCODE -ne 0) { throw 'Cannot stage test pairs' }
Adb push (Join-Path $out 'nli-pairs.txt') "$remote/nli-pairs.txt"
Adb shell chmod 755 "$remote/classification_main" "$remote/nli_validation_main"
Adb shell "$remote/nli_validation_main $remote/model.tflite"
$process = Start-Process -FilePath $adb -ArgumentList @('-s', $serial, 'shell', "$remote/classification_main $remote/model.tflite $remote/tokenizer.json $remote/nli-pairs.txt") -NoNewWindow -Wait -PassThru -RedirectStandardOutput (Join-Path $out 'classification-device-output.txt') -RedirectStandardError (Join-Path $out 'classification-device-stderr.txt')
if ($process.ExitCode -ne 0) { throw "Android forward failed: $($process.ExitCode)" }
& 'C:\Program Files\WSL\wsl.exe' -d OpenJevResearch -u root -- python3 /mnt/f/Android/Projects/research/verify_classification.py --android --native-output /mnt/f/Android/Projects/research/results/android/classification-device-output.txt --output /mnt/f/Android/Projects/research/results/android/classification-device-verification.json
if ($LASTEXITCODE -ne 0) { throw 'Android logits or tokenizer verification failed' }
Write-Host 'Android text inference and exact tokenizer/logits comparison PASSED.'
