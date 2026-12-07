#!/usr/bin/env bash
# Only invoke on a newly created disposable emulator; never on a physical device.
set -euo pipefail
artifact_dir="$(cd "$1" && pwd)"
output="$2"
mkdir -p "$output"
serial="$(adb devices | awk '$1 ~ /^emulator-/ && $2 == "device" {print $1}')"
[[ "$serial" =~ ^emulator-[0-9]+$ ]] || { echo "Require exactly one running emulator" >&2; exit 1; }
adb_cmd=(adb -s "$serial")
package=com.example.courtmatepickleballcourtmanager
# The instrumentation job built its own debug app; install the exact artifact from Android CI.
(cd "$artifact_dir" && sha256sum -c SHA256SUMS.txt)
"${adb_cmd[@]}" uninstall "$package" || true
"${adb_cmd[@]}" install "$artifact_dir/app-debug.apk"
"${adb_cmd[@]}" logcat -b crash -c
"${adb_cmd[@]}" shell am start -W -n "$package/.LoginActivity" | tee "$output/start.txt"
grep -q 'Status: ok' "$output/start.txt"
for attempt in $(seq 1 10); do
  "${adb_cmd[@]}" shell uiautomator dump /sdcard/courtmate-smoke.xml >/dev/null || true
  "${adb_cmd[@]}" pull /sdcard/courtmate-smoke.xml "$output/first-launch.xml" >/dev/null 2>&1 || true
  if grep -q "$package:id/authTitle" "$output/first-launch.xml" && grep -q 'Thiết lập chủ sân' "$output/first-launch.xml"; then break; fi
  sleep 2
done
grep -q "$package:id/authUsername" "$output/first-launch.xml"
grep -q 'Thiết lập chủ sân' "$output/first-launch.xml"
"${adb_cmd[@]}" exec-out screencap -p > "$output/first-launch.png"
"${adb_cmd[@]}" logcat -b crash -d > "$output/crash.txt"
if grep -q "Process: $package" "$output/crash.txt"; then
  cat "$output/crash.txt" >&2
  exit 1
fi
cp "$artifact_dir/SHA256SUMS.txt" "$output/"
echo "Verified exact APK install, launch and first-admin screen on isolated emulator"
