#!/usr/bin/env bash
# Runs inside the emulator step: the screenshots must be pulled before the emulator stops.
set -uo pipefail
./gradlew :app:connectedDebugAndroidTest --no-daemon
status=$?
mkdir -p app/build/screenshots
adb pull /data/local/tmp/chefos_shots app/build/screenshots || echo "Tidak ada screenshot."
exit $status
