#!/system/bin/sh
root=/data/local/tmp/openjev-nli-4k
cd "$root" || exit 2
getprop ro.build.fingerprint > threads4-before.txt
dumpsys battery >> threads4-before.txt
dumpsys thermalservice >> threads4-before.txt
./benchmark-threads model.tflite inputs.txt 4 1 > threads4.jsonl 2> threads4-stderr.txt
code=$?
echo "$code" > threads4-exit.txt
dumpsys battery > threads4-after.txt
dumpsys thermalservice >> threads4-after.txt
exit "$code"
