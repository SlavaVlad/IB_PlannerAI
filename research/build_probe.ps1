$ErrorActionPreference = 'Stop'
if (!$env:JAVA_HOME) { $env:JAVA_HOME = 'F:\Android\Studio\jbr' }
if (!$env:ANDROID_HOME) { $env:ANDROID_HOME = 'F:\Android\SDK' }
$root = Split-Path $PSScriptRoot -Parent
$probe = Join-Path $PSScriptRoot 'android'
$lib = Join-Path $PSScriptRoot 'results\android\libopenjev_nli_jni.so'
if (!(Test-Path $lib)) { throw 'Build ARM64 JNI library first with build_classification_android.sh' }
New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot 'results\android\jniLibs\arm64-v8a') | Out-Null
New-Item -ItemType Directory -Force (Join-Path $probe 'src\main\kotlin\dev\tishe\openjev') | Out-Null
Copy-Item -Force $lib (Join-Path $PSScriptRoot 'results\android\jniLibs\arm64-v8a\libopenjev_nli_jni.so')
Copy-Item -Force (Join-Path $probe 'OpenJevNli.kt') (Join-Path $probe 'src\main\kotlin\dev\tishe\openjev\OpenJevNli.kt')
& (Join-Path $root 'gradlew.bat') -p $probe assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Probe APK build failed: $LASTEXITCODE" }
