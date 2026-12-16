# Android probe

This is an isolated debug application, not the planner. It calls the custom LiteRT-LM ClassificationEngine through JNI/Kotlin and displays a one-pair FP32 equivalence check. No INTERNET permission; no calendar actions.

1. Build native ARM64 artifacts: `build_classification_android.sh` in WSL.
2. Build APK: `powershell.exe -NoProfile -ExecutionPolicy Bypass -File research/build_probe.ps1` from project root. Uses Studio JBR and local SDK if JAVA_HOME/ANDROID_HOME are absent.
3. Stage local model/tokenizer via `stage_android_model.sh` in WSL. FP32 artifact is about 3 GB and is intentionally not bundled in APK.
4. With an authorized ARM64 phone, run `research/deploy_probe.ps1` (optional `-Serial SERIAL`). Requires enough phone space for staging plus app-private copy (about 6 GB peak).
5. Press verification button. Loading and inference execute off main thread. PASS only covers this one pair; CLI runs all 11 pairs with `research/run_android_cli.ps1` and `verify_classification.py`.

Native sources: `research/native/engine`; Kotlin binding source: `OpenJevNli.kt` (copied to generated `binding` folder during build). Generated JNI libraries: `research/results/android/jniLibs/arm64-v8a`.

Limitations: fixed 58-token bucket; FP32 mobile memory/latency and quality are not yet validated. The app reports an error rather than truncating long input. No supported `.litertlm` classification bundle exists yet.
