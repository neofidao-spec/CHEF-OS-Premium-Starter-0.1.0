#!/usr/bin/env bash
# Runs inside the emulator step: the screenshots must be pulled before the emulator stops.
# The test timeout keeps a hung instrumented run from occupying the job for its full limit,
# and logcat is captured so a failure shows where the app stopped.
set -uo pipefail

timeout 20m ./gradlew :app:connectedDebugAndroidTest --no-daemon
status=$?

mkdir -p app/build/screenshots
adb pull /data/local/tmp/chefos_shots app/build/screenshots || echo "Tidak ada screenshot."

if [ "$status" -ne 0 ]; then
  adb logcat -d -t 2000 > app/build/diagnostics-logcat.txt 2>/dev/null || true
fi
exit $status
