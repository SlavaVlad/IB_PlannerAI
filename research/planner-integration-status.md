# Main application: OpenJev INT8 integration

## Type / consent correction (2026-12-16)

User explicitly requires no type clarification and no separate task-conversion consent. Removed taskConsent field, checkbox, UNKNOWN-type validation and task consent validation. Type remains internal automatic selection. Only final card confirmation remains. Added regression tests for all internal kinds and TASK confirmation without extra checkbox. This supersedes earlier notes about retained task-conversion consent.

## Settings and hold-to-talk (2026-12-16)

- Added persistent local day anchors (10:00 / 15:00 / 19:00 defaults) and ordinary duration (60 min default), editable in Settings. Changes apply to the next analysis.
- Missing exact start time: three extra real NLI calls rank configured anchors with period-of-day hypotheses; alternatives remain selectable in confirmation card. Explicit/invalid or ambiguous parsed times are not silently replaced. This path is now up to eight forwards, not the former five-call policy; performance/quality must be measured separately.
- Hold-to-talk uses Android on-device SpeechRecognizer only (no fallback to remote service), RECORD_AUDIO permission and service visibility query. Release stops recognition; final recognized text is auto-analyzed. First permission grant requires another hold. Gesture cancellation / Activity stop cancels instead of submitting; provider errors surface without automatic analysis. Russian offline recognition availability and actual microphone round trip still need manual validation.
- Final APK/test APK builds, 25 unit tests and lint passed. All eight selected device tests passed (31.532s): six Compose checks, settings persistence, real JNI + overflow + missing-time alternatives. On-device speech API available=true; actual Russian microphone recognition remains unverified. Five-call cold analysis 11,267ms; eight-call warm analysis 14,005ms. For “Запиши встречу с коллегами завтра вечером.” model selected 15:00 rather than expected evening 19:00: mechanics pass, semantic ranking quality does not; alternatives remain visible. No calendar writes. App reopened after tests.

## Prototype continuation (2026-12-16)

Implemented after the device-tested baseline below:
- SAF `OpenDocument` import of each approved model/tokenizer file; bounded streaming copy, exact size and SHA-256 allowlist, fsync and same-directory atomic rename. Invalid imports preserve installed files. No storage or Internet permission required. Files must be transferred to device Downloads separately; no hosted distribution added.
- SHA-256 verification before first lazy JNI load. Import/inference share a process lock; replacement after model loading is refused until process restart. Integrity hashing adds cold-start work and has not been timed on device.
- Calendar Provider replaces ACTION_INSERT. READ/WRITE_CALENDAR are requested contextually after explanation; writable visible calendar selected before confirmation. Insert is followed by read-back verification of calendar/title/description/start/end/all-day. Sync is explicitly not guaranteed. No reminder added.
- Save attempt is single-shot per draft, including ambiguous provider errors; requires new request after checking calendar to avoid accidental duplicates. This is an in-memory guard, not cross-process durable idempotency.
- Added instrumentation tests for invalid-import preservation and calendar-selection gate. These new tests have NOT run on device.
- Final APK and instrumentation APK builds, unit tests and lint all completed successfully (14s final build). Instrumentation tests compiled but were not executed.
- Device reconnected (9413e1e2). Initial 7-test run: 6 pass, real JNI test fails explicitly because app-private model absent; Gradle test runner also removes app afterward. Reinstalled APK manually; staging approved fixture files in app cache and running import test via direct `am instrument` to preserve data between runs. No calendar permission granted or event written in this run yet.
- Approved importer round trip passed on phone via file-URI fixtures staged in cache (not SAF picker UI). Separate direct instrumentation run passed all 6 selected tests: real JNI+overflow, invalid import guard, four Compose UI checks. New analyzer/JNI elapsed 10,634 ms includes initial integrity verification + lazy loading + five calls, single short request; no calendar write. Invalid-file test also passed in the initial run before engine loading (actual validation path); later run hits active-model guard. App manually installed and launched, assets preserved. Calendar runtime permissions remain ungranted; user confirmation/provider round trip not yet tested.
- Previous ADB disconnect resolved; device checks in progress. Previous 10.34s result applies only to old analyzer/JNI test, not new integrity verification or provider flow.

Remaining: real device import + permission denial + event/all-day provider round trip + actual Activity pipeline cold/warm timing; Russian policy regression/quality evaluation; generated title (not implemented); standard .litertlm packaging (not implemented). Backend remains custom ClassificationEngine added to LiteRT-LM source, separate TFLite+tokenizer files, not stock generative API.

## Implementation

- Main app uses Koin `PlannerAnalyzer` → `NliPlannerAnalyzer` → `LocalNliClassifier` → JNI `ClassificationEngine` → LiteRT CPU with four threads.
- Five actual independent NLI calls per request: event, task,15 minutes,60 minutes,all day. This is NOT five options per each of multiple stages; total calls are explicitly five for this initial policy.
- Each hypothesis uses the real user premise and full pair tokenization. Native engine rejects pairs over512 tokens; no truncation.
- Native model loaded lazily on a background dispatcher and reused. UI reports elapsed text-analysis time, not calendar persistence time.
- UI simplified at user request: text + Create, then concise summary + Confirm; technical notices/timing/examples/voice removed from screen. Edit/cancel, required-field errors, task conversion consent and calendar choice retained. Missing model import shown only when files absent. Confirmation is now the second screen's explicit button, not an additional modal. Updated Compose tests; APK/test APK builds, unit tests and lint passed; all four updated Compose tests passed on phone (4.243s). APK installed and MainActivity reopened.
- Kind is always preselected as EVENT or TASK by the larger `entailment - max(contradiction, neutral)` margin (double arithmetic); exact ties default to EVENT. User explicitly requested forced preselection even for weak support on 2026-12-16. Ambiguous support (both/neither) is disclosed, no calibrated confidence claim. Model failures still fail instead of choosing a type. Task-to-event consent and final save confirmation unchanged.
- Date/time extraction remains rules-based and disclosed. Explicit durations/end time take priority over NLI proposals. Title remains an editable fragment, not generation.
- NLI failure does not silently fall back to rules. Error is displayed and manual entry remains available.
- Existing confirmation dialog and external calendar intent remain unchanged. No autonomous calendar writes; ACTION_INSERT does NOT establish persistence.

## Development installation

Build ARM64 JNI using `build_classification_android.sh`, copy `results/android/libopenjev_nli_jni.so` into `app/src/main/jniLibs/arm64-v8a/`, then build app. Binding is under `app/src/main/java/dev/tishe/openjev/OpenJevNli.kt`.

`deploy_planner_int8.ps1` installs debug APK and stages the already measured512-token INT8 model and tokenizer into app-private `files/openjev/`. This is development deployment using ADB/run-as, NOT production model distribution. No INTERNET permission is added. Verify printed SHA256 against stored artifacts. Missing assets fail explicitly.

## Verification status

Native512 INT8 timings and diagnostics are in `target-512-status.md`. Main APK build, unit tests and lint completed successfully. Debug APK installed on Nothing Phone (2), INT8 model and tokenizer staged in app-private storage. Device model SHA256 `18c3f45607b4faa192aaf159d2a0a4c1e1d25a37404bb2960277d023804923cf` matches the measured artifact; tokenizer SHA256 `d73c2c5f7aa0ed522c8d96ef3524739eb61e3c78e74839a2ce4a1c56ea340a20`. `connectedDebugAndroidTest` completed successfully on Nothing Phone (2): 5 tests, 0 failures/errors/skipped. Real INT8 text pipeline (5 calls including lazy model/tokenizer creation) logged 10,340 ms, kind=EVENT, with expected extracted date/start/end. Overflow rejection passed. UI tests passed for empty input, invalid manual draft, and mandatory confirmation/cancellation before calendar callback. UI confirmation test uses a stub analyzer and callback; it is not an actual calendar persistence test. Evidence copied to `results/planner-integration/{device-tests.xml,timing-log.txt}`. Integrated analyzer/JNI runtime PASS for this single synthetic request; actual Activity-to-calendar persistence end-to-end PASS remains unestablished.

The existing nine-case desktop smoke set used different direct hypotheses, so it does not validate this planner policy. Broader policy tests, overflow behavior, ABI support, memory lifecycle, model installation UI, production integrity/licensing, calendar persistence verification and end-to-end30-second timing remain follow-up work.
