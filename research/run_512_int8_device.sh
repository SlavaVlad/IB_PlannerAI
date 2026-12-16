#!/system/bin/sh
root=/data/local/tmp/openjev-nli-512
cd "$root" || exit 2
if pidof benchmark-threads >/dev/null || pidof benchmark-512 >/dev/null; then
  echo 'Another benchmark is running; refusing concurrent inference' >&2
  exit 3
fi
if test -f int8.jsonl; then
  echo 'Previous INT8 results exist; refusing overwrite' >&2
  exit 4
fi
getprop ro.build.fingerprint > int8-before.txt
dumpsys battery >> int8-before.txt
dumpsys thermalservice >> int8-before.txt
./benchmark-512 model-int8.tflite inputs.txt 4 3 > int8.jsonl 2> int8-stderr.txt
code=$?
echo "$code" > int8-exit.txt
dumpsys battery > int8-after.txt
dumpsys thermalservice >> int8-after.txt
exit "$code"
