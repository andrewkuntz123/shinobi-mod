#!/usr/bin/env bash
# Compiles once, then runs each named in-game test in its own game and folder, up to HM_JOBS (default 3) at a time.
#   tools/test.sh CombatTest PeopleTest SurvivalWorldTest:1001
# The games use what was compiled at the start, so sources may be edited while they run.
# Logs and screenshots: build/run/lane-<name>/ and build/lanes/<name>.log
cd "$(dirname "$0")/.." || exit 2
jobs_max=${HM_JOBS:-3}
mkdir -p build/lanes
if ! ./gradlew gametestClasses clientClasses --console=plain > build/lanes/compile.log 2>&1; then
	grep -E 'error:|FAILED|went wrong' -A2 build/lanes/compile.log | head -50
	exit 1
fi
run() {
	local test=${1%%:*} seed="" lane=${1//:/-} code
	[[ $1 == *:* ]] && seed=${1#*:}
	HM_LANE=$lane HM_TEST=$test HM_SEED=$seed timeout "${HM_LIMIT:-170}" ./gradlew runClientGameTest -x compileJava -x compileClientJava -x compileGametestJava --console=plain > "build/lanes/$lane.log" 2>&1
	code=$?
	echo $code > "build/lanes/$lane.exit"
	echo "== $lane: exit $code"
	grep -hE 'HM-TEST|AssertionError: |BUILD|step failed|Could not settle|ran out before|went wrong' -A1 "build/lanes/$lane.log" | grep -vE '^--|^\s*at |FormattedException' | sed 's/.*\[STDOUT\]: //' | cut -c1-260 | awk '!seen[$0]++' | head -40
}
rm -f build/lanes/*.exit
for item in "$@"; do
	while [ "$(jobs -rp | wc -l)" -ge "$jobs_max" ]; do wait -n; done
	run "$item" &
done
wait
[ "$(cat build/lanes/*.exit | grep -vc '^0$')" -eq 0 ]
