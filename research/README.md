# OpenJev / LiteRT-LM PoC

Исследовательский стенд; Android-приложение не изменено. FP32 CPU-эталон выполнен (4 smoke-кейса, 11 forward). Portable LiteRT-граф исполнен на всех 11 вариантах с right-padding до 58 токенов: максимальная абсолютная ошибка `1.621246337890625e-05`, допуски `atol=rtol=1e-4`. Это пока standalone Interpreter, не Engine/Session LiteRT-LM. Native `NliExecutor` и CLI подготовлены в `research/native`, сборка/запуск desktop через `build_nli_desktop.sh`. Baseline Android ARM64 CLI собран; устройство ещё не проверено.

## Зафиксировано

`manifest.json`: LiteRT-LM v0.20.0, commit `95df4c2a932b4917ace66fcfef6c154e8d2a6699`, Bazel 7.6.1; OpenJev revision и checkpoint 0.8B. Транзитивные исходники LiteRT определяются upstream WORKSPACE/lock-файлами, не выбираются независимо наугад. Клонирование исходников выполнено без LFS blobs; baseline-скрипт отдельно получает Android blobs. Основные пины Python в `requirements-reference.txt` установлены, импорт классификатора проверен; полный freeze сохранён в `/root/openjev-research/results/reference-freeze.txt`. Инференс и portable FP32-конвертация подтверждены на smoke-наборе; качество продукта и Android-инференс не подтверждены.

## Окружение ПК

- Windows: RAM 31.9 GiB; свободно на F: около 202.5 GiB при первоначальной диагностике.
- WSL2: дистрибутив `OpenJevResearch`, Ubuntu 24.04.5 LTS, диск в `F:\Android\WSL\OpenJevResearch`; установка разрешена пользователем.
- В Linux установлены Bazel 7.6.1, Clang 18.1.3, OpenJDK 17, NDK r28b (28.1.13356709), uv 0.13.12 и Python 3.13.18.
- Среда `/root/openjev-research/.venv`: CPU PyTorch 2.15.0+cpu, Transformers 5.25.0; FP32-инференс проверен на 11 smoke-вариантах. Конвертер изолирован в `.venv-converter` с torch 2.14.
- Исходники и сборочный кэш находятся в Linux filesystem, стенд — `/root/openjev-research`.
- Телефон в Windows ADB при последней проверке не обнаружен.

Для Android upstream документирует Linux/macOS host, NDK r28b+. Используем WSL2; Windows NDK не используется как Linux NDK. Baseline-сборка запущена через `baseline_wsl.sh`, результат ожидается.

## Python-эталон

После установки Python 3.13 (или в Linux):

```powershell
py -3.13 -m venv research/.venv
research/.venv/Scripts/python -m pip install -r research/requirements-reference.txt
research/.venv/Scripts/python research/download_model.py
research/.venv/Scripts/python research/reference.py --model-dir research/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long --output research/results/reference-fp32.json
```

Загрузка весов — явный отдельный шаг. Инференс читает только локальные файлы с `local_files_only=True`, `trust_remote_code=False`. Upstream Python не исполняется. FP32 CPU сначала; BF16 отдельным прогоном с `--dtype bfloat16`. Шаблон NLI, last-nonpad pooling и score head повторяют upstream `modeling_openjev.py` без cache. Относительные оценки вычисляются в log-space, математически как нормализация entailment, без underflow. Они не калиброваны.

`cases.json` — только обезличенный smoke-набор, не независимая оценка качества. `reference.py` сохраняет токены, masks, raw logits, NLI softmax, ranking, версии, SHA-256 локальных файлов и набора. Запрос длиннее лимита отклоняется, не обрезается скрыто. Пустой premise включён как тест; tokenizer input всё равно содержит гипотезу. Каждый вариант оценивается независимо; batching/padding equivalence — последующая отдельная проверка.

## Неизменённая сборка Android

На Linux нужны Git LFS, clang, Bazel 7.6.1 и Linux NDK r28b+. В WSL лучше держать исходники и Bazel cache в Linux filesystem. Сохранить тот же upstream commit; запускать `bash research/build_android.sh`. Скрипт проверяет host/commit/Bazel/NDK и явно получает Android prebuilt blobs. Сам скрипт ещё не запускался; дополнительные upstream зависимости могут выявиться при сборке.

Результат baseline: `bazel-bin/runtime/engine/litert_lm_main`. Это CLI, не AAR приложения. После сборки нужен отдельный поддерживаемый `.litertlm` checkpoint с зафиксированными revision/license/SHA и проверка CPU на телефоне. Такой артефакт пока не выбран и не загружен.

## Native-находки v0.20.0

- `runtime/executor/llm_executor_base.h` имеет `DecodeLogits`, но контракт — `[batch, sequence_length, vocab_size]`, decode языковой модели, **не NLI head**.
- `runtime/core/session_advanced.h` имеет `RunTextScoring`: сумма negative log probability токенов target_text после prefill; это не три классификационных логита.
- JNI находится в `kotlin/java/com/google/ai/edge/litertlm/jni/`.

Реализован начальный отдельный `NliExecutor` через CompiledModel (исходники в `research/native`, копируются в `runtime/executor/nli` Linux checkout). Он не использует vocabulary/sampler, проверяет имена/типы/формы, возвращает три raw logits и запрещает скрытое усечение. Desktop build/run запущен; Engine/Session, упаковка и JNI пока не подключены. Не патчить sampler так, чтобы три класса притворялись vocabulary.

## Следующие проверки

1. Поднять Linux/NDK/Bazel и Python 3.13; baseline build и Python inference.
2. Зафиксировать конвертер и попробовать экспорт без quantization; сохранить ошибку unsupported ops, если есть.
3. До сравнения определить численные допуски; сравнить IDs, masks, logits, ranking и пограничные случаи. FP32/BF16/quantized имеют разные критерии.
4. Только после этого native classification adapter; CPU на Snapdragon 8 Gen 1/12 GB, затем ускорители при подтверждённой поддержке.

Веса/vendor/results/venv исключены через корневой `.gitignore`. Логи с реальными пользовательскими запросами в этот стенд не добавлять.
