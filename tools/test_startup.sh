#!/usr/bin/env bash
# Starts the finished game over and over and counts crashes while loading, with the mod and without it.
# Usage: tools/test_startup.sh [rounds]   Each round starts four copies: two with the mod, two without.
cd "$(dirname "$0")/.." || exit 2
rounds=${1:-4}
mkdir -p build/start-profile build/lanes
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false overrideWidth:1920 overrideHeight:1080 > build/start-profile/options.txt
rm -f build/lanes/start-*.txt
start() { # name, round
	log=build/lanes/start-$1-$2.txt
	HM_LANE=start-$1 HM_PERF=1 HM_PROFILE=build/start-profile timeout 60 ./gradlew releaseClient --console=plain > "$log" 2>&1 &
	pid=$!
	while kill -0 $pid 2>/dev/null; do
		if grep -q 'atlas/shulker_boxes' "$log"; then
			sleep 3 # the crash being looked for happened around here
			if kill -0 $pid 2>/dev/null; then
				kill $pid
				wait $pid 2>/dev/null
				echo "$1 loaded"
				return
			fi
		fi
		sleep 0.5
	done
	wait $pid
	echo "$1 FAILED with $? $log $(grep -o 'exit value [-0-9]*.*' "$log" | head -1)"
}
for round in $(seq "$rounds"); do
	start mod1 "$round" & start mod2 "$round" &
	HM_BARE=1 start bare1 "$round" & HM_BARE=1 start bare2 "$round" &
	wait
done | sort | uniq -c
