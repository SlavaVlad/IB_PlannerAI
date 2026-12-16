# Native NLI extension status

## Confirmed

- LiteRT-LM checkout: v0.20.0 / `95df4c2a932b4917ace66fcfef6c154e8d2a6699`.
- Custom `runtime/executor/nli:NliExecutor`, built via upstream Bazel dependencies, executes the portable OpenJev FP32 graph using LiteRT CompiledModel CPU/XNNPACK.
- 11/11 native forwards match the PyTorch reference at `atol=rtol=1e-4`; maximum absolute error `1.621225634806933e-05` (rounded CLI output).
- First native forward 2.108 s; subsequent forwards 0.652–0.977 s in this run. Not a controlled benchmark; thread count is currently runtime default.
- Results: `results/nli-native-verification.json`.

- `native/engine`: separate public `ClassificationEngine` accepts premise/hypothesis, applies OpenJev NLI template, uses LiteRT-LM's HuggingFaceTokenizer and invokes NliExecutor. Desktop build/run PASSED: all 11 text pairs have exact tokenizer IDs and matching logits, max error `1.621225634806933e-05`; `results/classification-engine-verification.json`.
- `native/nli_validation_main.cc`: all eight invalid length/mask/ID cases PASSED (rejected before inference).
- Android ARM64 classification CLI, validation CLI and JNI shared library built successfully in 44.415 s. ELF dependencies are Android system libraries only; all three expected JNI symbols exported.

- Android device CLI PASSED all 11 text pairs: exact tokenizer IDs, maximum absolute logits error `1.5258804931583825e-05`, `atol=rtol=1e-4`. Eight invalid inputs rejected on device.
- Probe APK built and installed: `android/build/outputs/apk/debug/OpenJevNliProbe-debug.apk`.
- Activity → Kotlin → JNI → ClassificationEngine → OpenJev smoke PASSED on device: logits `[3.2012691, 0.680667, -2.666166]`, load + first forward `5.289076508 s` (not warm inference latency). UI evidence: `results/android/jni-probe-pass.xml`.

## Reproduction

- `native/engine/nli_jni.cc`, `android/OpenJevNli.kt`: custom JNI/Kotlin binding; UTF-8 byte arrays preserve Russian/emoji without modified-UTF-8 conversion. Registry retains an engine while calls are in flight; engine serializes inference.
- `build_classification_android.sh`: builds ARM64 text CLI, JNI shared library and input validation executable. Artifacts go to `results/android`.

## Boundaries

This is a custom classification extension to the LiteRT-LM source tree, not upstream autoregressive Engine/Session support for OpenJev. The desktop text engine and Android CLI are verified on all 11 smoke pairs; Android JNI is verified on one pair. Packaging still uses separate `.tflite` and `tokenizer.json`; no classification `.litertlm` metadata/bundle is implemented. Android app is unchanged.

The graph is FP32, about 3 GB, fixed `[1,58]`; longer input is rejected, not truncated. Product quality, practical lengths, mobile memory and latency, quantization and accelerators remain unvalidated. ADB is now authorized: Nothing A065/Pong, Android 16/API 36, ~11 GiB total RAM; preflight MemAvailable ~4.5 GiB, /data available 153 GiB. Device CLI and JNI smoke execution PASSED. Production memory, sustained latency and product quality remain unvalidated.
