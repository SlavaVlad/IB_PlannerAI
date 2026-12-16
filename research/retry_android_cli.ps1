$ErrorActionPreference = 'Stop'
$adb = 'F:\Android\SDK\platform-tools\adb.exe'
$remote = '/data/local/tmp/openjev-nli-probe'
$out = Join-Path $PSScriptRoot 'results\android'
$process = Start-Process -FilePath $adb -ArgumentList @('-s', '9413e1e2', 'shell', "$remote/classification_main $remote/model.tflite $remote/tokenizer.json $remote/nli-pairs.txt") -NoNewWindow -Wait -PassThru -RedirectStandardOutput (Join-Path $out 'classification-device-output.txt') -RedirectStandardError (Join-Path $out 'classification-device-stderr.txt')
if ($process.ExitCode -ne 0) { throw "Android forward failed: $($process.ExitCode)" }
& 'C:\Program Files\WSL\wsl.exe' -d OpenJevResearch -u root -- python3 /mnt/f/Android/Projects/research/verify_classification.py --android --native-output /mnt/f/Android/Projects/research/results/android/classification-device-output.txt --output /mnt/f/Android/Projects/research/results/android/classification-device-verification.json
if ($LASTEXITCODE -ne 0) { throw 'Android logits or tokenizer verification failed' }
