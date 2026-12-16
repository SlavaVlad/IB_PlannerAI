#!/system/bin/sh
root=/data/local/tmp/openjev-nli-4k
cd "$root" || exit 2
if pidof benchmark-threads >/dev/null; then
  echo 'Another benchmark is running; refusing concurrent inference' >&2
  exit 3
fi
if test -f block-inverse.jsonl; then
  echo 'Previous block-inverse results exist; refusing overwrite' >&2
  exit 4
fi
getprop ro.build.fingerprint > block-inverse-before.txt
dumpsys battery >> block-inverse-before.txt
dumpsys thermalservice >> block-inverse-before.txt
./benchmark-threads model-block-inverse.tflite inputs.txt 4 1 > block-inverse.jsonl 2> block-inverse-stderr.txt
code=$?
echo "$code" > block-inverse-exit.txt
dumpsys battery > block-inverse-after.txt
dumpsys thermalservice >> block-inverse-after.txt
exit "$code"
