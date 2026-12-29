#!/usr/bin/env bash
# Checks the finished JAR in production copies of the game, outside the development setup:
# two players fighting in one world, two players watching the attack and rebuilding together, two players fighting Hollowmaw,
# and one player running the combat test. Five games at a time at most.
# Logs: build/lanes/release-*.log   Screenshots: build/run/release-*/screenshots
cd "$(dirname "$0")/.." || exit 2
mkdir -p build/lanes
./gradlew jar gametestJar --console=plain > build/lanes/compile.log 2>&1 || { grep -E 'error:|went wrong' -A3 build/lanes/compile.log | head -40; exit 1; }
client() {
	timeout 400 ./gradlew releaseClient --console=plain > "build/lanes/release-$HM_LANE.log" 2>&1
	echo $? > "build/lanes/release-$HM_LANE.exit"
}
export -f client
pair() { # lane suffix, part, port
	HM_LANE=Aoi$1 HM_NAME=Aoi HM_TEST=PartyTest HM_SEED=$2 HM_PARTY=$3 bash -c client &
	HM_LANE=Ren$1 HM_NAME=Ren HM_TEST=PartyTest HM_SEED=$2 HM_PARTY=$3 bash -c client &
}
# Name one part (fight, scene, moon or solo) to run only that.
names=""
if [ -z "$1" ] || [ "$1" = fight ]; then pair "" "" 25599; names+=" Aoi Ren"; fi
if [ -z "$1" ] || [ "$1" = scene ]; then pair Scene scene 25598; names+=" AoiScene RenScene"; fi
if [ -z "$1" ] || [ "$1" = solo ]; then HM_LANE=solo HM_TEST=CombatTest bash -c client & names+=" solo"; fi
wait
if [ -z "$1" ] || [ "$1" = moon ]; then pair Moon moon 25597; names+=" AoiMoon RenMoon"; fi
wait
code=0
for name in $names; do
	result=$(cat "build/lanes/release-$name.exit")
	[ "$result" = 0 ] || code=1
	echo "== $name: exit $result"
	grep -hE 'HM-TEST|AssertionError|Exception:|went wrong|step failed|Hollow Moon is rising' -A1 "build/lanes/release-$name.log" | grep -vE '^--|^\s*at |Realms|SignedJWT|Win32Exception' | sed 's/.*\[STDOUT\]: //' | cut -c1-240 | awk '!seen[$0]++' | head -30
done
exit $code
