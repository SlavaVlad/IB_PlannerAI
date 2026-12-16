# Target workload: 4096 tokens × 5 options

- Exactly 4096 tokens per complete synthetic NLI input, including template and hypothesis. Five independent forward passes, not a batch. This measures performance, not planner quality.
- FP32 PyTorch reference completed for all five inputs (`reference_4k.py`).
- Separate fixed `[1,4096]` portable LiteRT graph exported successfully (`export_4k.sh`). The 58-token baseline is preserved.
- Eager wrapper and exported-program replay matched the first 4K reference at `atol=rtol=1e-4`. Android FP32 runtime equivalence is now verified on all five inputs (see results below).
- Export took 15m08s with peak host RSS 13,142,168 KiB; these are conversion costs, NOT phone inference measurements.
- ARM64 benchmark built successfully (`build_benchmark_android.sh`).

## Device protocol

`benchmark_4k_device.ps1` stages a separate model under `/data/local/tmp/openjev-nli-4k`, stops the earlier probe app, records device/battery/thermal/memory state, then runs the native benchmark.

Benchmark: model creation measured separately; three consecutive rounds of five forwards, no hidden warmup. Each forward records logits and duration, and each series records total wall/inference time. RSS and process high-water memory are recorded using `/proc/self/status` and `getrusage`. First forward is first after model creation, not a guarantee of cold OS file cache. Runtime CPU thread configuration remains the same default as NliExecutor.

Scope: LiteRT-LM custom NliExecutor / LiteRT CompiledModel CPU, pretokenized inputs; excludes tokenizer, Kotlin/JNI and planner UI. Inputs and full reference are saved. `verify_4k_benchmark.py` requires all 15 forwards and compares every logit at predeclared `atol=rtol=1e-4` before writing `verified-benchmark.json`.

Raw results: `research/results/target-4k/`.

## Device result (partial protocol, validated full first series)

Nothing Phone (2), Android 16, CPU/XNNPACK, FP32:
- Model creation: 6.498668174 s.
- First five 4096-token forwards: 128.7640436, 122.0168403, 123.849444, 159.7777264, 151.935923 s.
- Full first series wall time: 686.3619284 s (11 min 26.36 s), excluding model creation.
- Process peak RSS/HWM: 4,861,820 KiB (~4.64 GiB).
- Three additional forwards saved: 149.8892911, 155.1746944, 133.7018824 s.
- All eight saved outputs verified at atol=rtol=1e-4, max absolute error 6.783005517574381e-05.
- Harness reported Shell.NotFoundError; benchmark process absent on subsequent ADB check. No exit code or after-state captured; termination cause is unknown, not established OOM. Three-round protocol is NOT complete.
- Verification: `results/target-4k/verified-partial-benchmark.json`. Do not label this a completed 15-forward benchmark. First full 4096×5 series is measured, not extrapolated.

## Four-thread FP32 result

One complete 4096×5 series completed with remote exit 0 (`run_threads4_device.sh`).
- Model creation: 8.397985882 s.
- Forwards: 57.6678393 / 68.41416836 / 66.90990034 / 64.25754518 / 67.88329945 s.
- Series wall time: 325.1366864 s; load plus series: 333.534672282 s.
- Peak HWM: 4,413,516 KiB.
- All five outputs pass the unchanged FP32 tolerance; maximum absolute error 6.783005517574381e-05.
- Evidence: `results/target-4k/verified-threads4.json`, raw `threads4*` logs including remote exit, thermal/battery before and after.
- This is a complete one-round experiment, not completion of the original three-round protocol. Roughly 2.1× improvement over the original first series; no controlled thermal equivalence claimed.

## Dynamic INT8 experiment

Separate artifact: 805,201,024 bytes (767.90 MiB), approximately 3.8× smaller than FP32. Desktop diagnostics on all five synthetic 4K inputs produce finite outputs and matching top labels, but max absolute logit errors are 0.1630 / 0.3257 / 0.2908 / 0.2460 / 0.3031. FP32 tolerance is NOT met. No task-quality acceptance threshold has been established; matching top labels is not quality validation.

The four-thread Android INT8 one-round benchmark completed with remote exit 0 (`run_int8_device.sh`). Model creation: 6.073551873 s. Forwards: 36.64794983 / 39.63697967 / 39.09971629 / 37.97783759 / 40.92064462 s. Series wall time: 194.2852776 s; load plus series: 200.358829473 s. Peak HWM: 2,244,228 KiB (~2.14 GiB). All outputs finite, top labels match FP32 on these five inputs, but maximum absolute error vs FP32 is 0.33840879794014894; vs desktop INT8 it is 0.330986976638504. Neither FP32 equivalence nor cross-platform INT8 numerical equivalence is established. Evidence: `results/target-4k/dynamic-int8/android-diagnostics.json` and raw `int8*` logs. This is approximately 1.67× faster than the four-thread FP32 series, still far outside the 30-second budget.

## Experimental inverse optimization

`delta_inverse_power_experiment.py` preserves the rejected nilpotent power-doubling attempt. Small random block tests passed (maximum error 5.96e-08), but full exported 4K replay returned NaN. Real captured activations show intermediate matrix powers around 1e17 and catastrophic cancellation; even FP64 power doubling did not recover acceptable accuracy. No LiteRT model was produced from that attempt.

`delta_inverse_patch.py` now uses recursive block triangular inversion instead. Full exported-program replay passed ALL FIVE 4096-token references at the unchanged atol=rtol=1e-4, with per-input max errors 2.0116567611694336e-06 / 4.76837158203125e-07 / 2.473592758178711e-06 / 1.3113021850585938e-06 / 9.201467037200928e-07. Exported graph: 37,935 nodes. Evidence on WSL: `/root/openjev-research/results/target-4k/block-inverse/{all-reference-replay.json,export-probe.json}` and `block-inverse-replay.log`. Separate LiteRT conversion is running via `convert_block_inverse.sh`; runtime correctness and device speed remain untested. This is not yet an accepted speed optimization.

Current measured CPU FP32 latency is unsuitable for interactive planner use. The 30-second end-to-end target has NOT been achieved; planner integration and confirmed calendar-write timing remain pending. Future long runs write logs/exit status on device independently of the host shell lifetime.
