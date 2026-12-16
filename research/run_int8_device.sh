#!/system/bin/sh
root=/data/local/tmp/openjev-nli-4k
cd "$root" || exit 2
if pidof benchmark-threads >/dev/null; then
  echo 'Another benchmark is running; refusing concurrent inference' >&2
  exit 3
fi
getprop ro.build.fingerprint > int8-before.txt
dumpsys battery >> int8-before.txt
dumpsys thermalservice >> int8-before.txt
./benchmark-threads model-dynamic-int8.tflite inputs.txt 4 1 > int8.jsonl 2> int8-stderr.txt
code=$?
echo "$code" > int8-exit.txt
dumpsys battery > int8-after.txt
dumpsys thermalservice >> int8-after.txt
exit "$code"
