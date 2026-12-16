# Target workload: 512 tokens × up to 5 options

User changed the active context limit from 4096 to 512 tokens. The limit applies to the complete NLI pair including template and hypothesis, not 512 premise tokens plus an extra hypothesis. Up to five independent NLI forwards remain required. The end-to-end 30-second goal and mandatory user confirmation before calendar write remain unchanged.

## Verified device result

Nothing Phone (2), Android 16, FP32 block-inverse model, four CPU threads. All three consecutive 512×5 series completed; remote exit 0.

- Model creation: 1.844486302 s (not proof of cold OS filesystem cache).
- Series wall times: 23.45337879 / 24.87605843 / 25.64249942 s.
- Model creation plus first series: 25.297865092 s.
- Individual forwards: 4.595863019–5.951064165 s.
- Peak process HWM: 4,148,764 KiB (~3.96 GiB).
- All 15 outputs pass unchanged `atol=rtol=1e-4`; max absolute error 8.582671020551658e-06 against FP32 reference.
- Evidence: `results/target-512/verified-benchmark.json` and raw `fp32*` logs including exit and battery/thermal snapshots.

This establishes native pretokenized inference within 30 seconds for these measured series, NOT end-to-end planner performance. Tokenization, Kotlin/JNI, UI, mandatory confirmation and confirmed calendar persistence are excluded; no planner task-quality claim. First measured load+series leaves about 4.70 seconds of the 30-second budget, with little margin and no guaranteed bound for later loads.

## Export and protocol

- Separate FP32 LiteRT model exported successfully: 3,019,434,416 bytes. Reduced context does not significantly reduce FP32 weight storage.
- Full exported-program replay passed all five 512-token references at unchanged `atol=rtol=1e-4`; maximum absolute error 2.7418136596679688e-06. These checks precede conversion and do not establish converted LiteRT runtime correctness.
- Model and inputs staged on the phone at `/data/local/tmp/openjev-nli-512/{model.tflite,inputs.txt}`.
- Detached `run.sh` launched: four CPU threads, three consecutive rounds of five forwards, no warmup. Device writes `fp32.jsonl`, stderr, exit status and before/after battery/thermal snapshots.
- Device benchmark completed and verified as described above; 30-second end-to-end goal is NOT established.

## Reproduction

- `reference_512.py`: generates exactly five synthetic 512-token pairs and FP32 reference logits. These are performance inputs, not a task-quality dataset.
- `export_512.sh`: creates a separate fixed-shape FP32 LiteRT model using the block-inverse candidate, with strict exported replay checks on all five references before conversion.
- Native benchmark now accepts either 512 or 4096 tokens, requires uniform input lengths, and checks the loaded model sequence length.
- `run_512_device.sh`: prepared Android protocol with four CPU threads, three rounds of five calls, no hidden warmup, separate loading time, logits, memory, remote exit status and thermal/battery snapshots.
- 512-token device speed and LiteRT numerical correctness are verified for this protocol above. Do not extrapolate these results to other contexts or planner quality.

## INT8 preference and next validation

User selected INT8 as the preferred deployment candidate. Separate dynamic weight-INT8 / activation-FP32 model created: 770,598,048 bytes (734.90 MiB). Android three-round protocol completed with exit0: load 0.984657135 s, series 8.357471612 / 8.66727109 / 8.832867237 s, load plus first series 9.342128747 s, peak HWM 1,215,208 KiB (~1.16 GiB). All15 outputs finite and identical between rounds on this device. Top NLI labels match FP32 on five synthetic inputs, but max absolute error vs FP32 is 0.5632610768031006 and vs desktop INT8 is 0.4733271598138429. Strict FP32 tolerance NOT met; cross-platform numerical equivalence and planner task quality NOT established. Evidence: `results/target-512/dynamic-int8/android-diagnostics.json`, raw `int8*` logs. Native timing meets30 seconds; end-to-end calendar timing remains unverified. Small Russian NLI smoke evaluation completed (`evaluate_512_smoke.py`): both FP32 and INT8 predicted the hand-authored expected NLI label on all9 examples (event request/negation, explicit/wrong/missing time, explicit/wrong/missing duration, missing date). Inputs were short33–41-token pairs padded to512, evaluated on desktop LiteRT, with direct hypotheses. This is not a held-out acceptance benchmark, phone quality measurement, full512-token semantic test, production prompt-policy test or proof of calibrated confidence. Evidence: `results/target-512/planner-nli-smoke.json`.

End-to-end confirmation is still blocked on integration: the current main application uses `RuleBasedParser`, not NLI, and `ACTION_INSERT` explicitly cannot verify calendar persistence. Native benchmark results cannot be reported as confirmed calendar-write timing. A truthful integrated test must include real NLI execution, full-pair token counting/overflow rejection, explicit user confirmation, and reliable persistence evidence.

## Preserved

Existing 4096-token models, references and logs remain under `results/target-4k` and are not overwritten. Main planner backend is not changed yet.

## Integration requirement

Before planner integration, define and test overflow handling for long real inputs. Never silently truncate an event's date/time/details or the NLI hypothesis. Token counting must use the model tokenizer on the full pair. A UI response requesting a shorter input or explicit reviewed splitting is preferable to unreported data loss. No production overflow policy has been implemented by this benchmark change.
