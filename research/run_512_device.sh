#!/system/bin/sh
root=/data/local/tmp/openjev-nli-512
cd "$root" || exit 2
if pidof benchmark-threads >/dev/null || pidof benchmark-512 >/dev/null; then
  echo 'Another benchmark is running; refusing concurrent inference' >&2
  exit 3
fi
if test -f fp32.jsonl; then
  echo 'Previous results exist; refusing overwrite' >&2
  exit 4
fi
getprop ro.build.fingerprint > fp32-before.txt
dumpsys battery >> fp32-before.txt
dumpsys thermalservice >> fp32-before.txt
./benchmark-512 model.tflite inputs.txt 4 3 > fp32.jsonl 2> fp32-stderr.txt
code=$?
echo "$code" > fp32-exit.txt
dumpsys battery > fp32-after.txt
dumpsys thermalservice >> fp32-after.txt
exit "$code"
