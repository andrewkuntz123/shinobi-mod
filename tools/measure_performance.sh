#!/usr/bin/env bash
# Measures frame and server times in the village with the finished JAR, at 1920x1080 with no frame limit.
# "moon" as an argument measures the fight with Hollowmaw instead.
# Needs the world left by "tools/test.sh SaveTest". Close other games first. Log: build/lanes/release-perf.log
cd "$(dirname "$0")/.." || exit 2
world="build/run/lane-SaveTest/saves/New World"
[ -d "$world" ] || { echo "Run tools/test.sh SaveTest first."; exit 2; }
profile=build/perf-profile
mkdir -p "$profile/saves/Perf"
cp -r "$world/." "$profile/saves/Perf/"
rm -f "$profile/saves/Perf/session.lock"
printf '%s\n' onboardAccessibility:false enableVsync:false maxFps:260 tutorialStep:none pauseOnLostFocus:false overrideWidth:1920 overrideHeight:1080 > "$profile/options.txt"
HM_LANE=perf HM_PERF=${1:-1} HM_WORLD=Perf HM_PROFILE=$profile timeout 170 ./gradlew releaseClient --console=plain > build/lanes/release-perf.log 2>&1
code=$?
grep -hoE '\[HM-PERF\].*' build/lanes/release-perf.log
grep -q INVALID build/lanes/release-perf.log && code=1
exit $code
