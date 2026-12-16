param([switch]$SkipPush)
$ErrorActionPreference = 'Stop'
$adb = 'F:\Android\SDK\platform-tools\adb.exe'
$out = Join-Path $PSScriptRoot 'results\target-4k'
$remote = '/data/local/tmp/openjev-nli-4k'
New-Item -ItemType Directory -Force $out | Out-Null
function Adb {
    & $adb -s 9413e1e2 @args
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $args" }
}
Adb get-state
Adb shell am force-stop dev.tishe.openjev.probe
Adb shell mkdir -p $remote
if (!$SkipPush) {
    Adb push (Join-Path $out 'openjev-nli-fp32.tflite') "$remote/model.tflite"
    Adb push (Join-Path $out 'inputs-4k.txt') "$remote/inputs.txt"
    Adb push (Join-Path $PSScriptRoot 'results\android\nli_benchmark_main') "$remote/benchmark"
    Adb shell chmod 755 "$remote/benchmark"
}
Adb shell 'getprop ro.product.model; getprop ro.build.fingerprint; cat /proc/meminfo; dumpsys battery; dumpsys thermalservice' | Out-File -Encoding utf8 (Join-Path $out 'device-before.txt')
$process = Start-Process -FilePath $adb -ArgumentList @('-s', '9413e1e2', 'shell', "$remote/benchmark $remote/model.tflite $remote/inputs.txt") -NoNewWindow -Wait -PassThru -RedirectStandardOutput (Join-Path $out 'device-benchmark.jsonl') -RedirectStandardError (Join-Path $out 'device-stderr.txt')
$code = $process.ExitCode
Adb shell 'cat /proc/meminfo; dumpsys battery; dumpsys thermalservice' | Out-File -Encoding utf8 (Join-Path $out 'device-after.txt')
Set-Content -Encoding utf8 (Join-Path $out 'device-exit-code.txt') $code
if ($code -ne 0) { throw "4K benchmark failed with exit $code; raw evidence saved" }
& 'C:\Program Files\WSL\wsl.exe' -d OpenJevResearch -u root -- /root/openjev-research/.venv/bin/python /mnt/f/Android/Projects/research/verify_4k_benchmark.py --directory /mnt/f/Android/Projects/research/results/target-4k
if ($LASTEXITCODE -ne 0) { throw '4K numerical verification failed; do not treat timings as validated inference' }
