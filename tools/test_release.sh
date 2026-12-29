#!/usr/bin/env bash
# Checks the finished JAR in production copies of the game, outside the development setup:
# two players fighting in one world, two players watching the attack and rebuilding together, and one player running the combat test.
# Logs: build/lanes/release-*.log   Screenshots: build/run/release-*/screenshots
cd "$(dirname "$0")/.." || exit 2
mkdir -p build/lanes
./gradlew jar gametestJar --console=plain > build/lanes/compile.log 2>&1 || { grep -E 'error:|went wrong' -A3 build/lanes/compile.log | head -40; exit 1; }
client() {
	timeout 280 ./gradlew releaseClient --console=plain > "build/lanes/release-$HM_LANE.log" 2>&1
	echo $? > "build/lanes/release-$HM_LANE.exit"
}
export -f client
HM_LANE=Aoi HM_NAME=Aoi HM_TEST=PartyTest HM_PARTY=25599 bash -c client &
HM_LANE=Ren HM_NAME=Ren HM_TEST=PartyTest HM_PARTY=25599 bash -c client &
HM_LANE=AoiScene HM_NAME=Aoi HM_TEST=PartyTest HM_SEED=scene HM_PARTY=25598 bash -c client &
HM_LANE=RenScene HM_NAME=Ren HM_TEST=PartyTest HM_SEED=scene HM_PARTY=25598 bash -c client &
HM_LANE=solo HM_TEST=CombatTest bash -c client &
wait
code=0
for name in Aoi Ren AoiScene RenScene solo; do
	result=$(cat "build/lanes/release-$name.exit")
	[ "$result" = 0 ] || code=1
	echo "== $name: exit $result"
	grep -hE 'HM-TEST|AssertionError|Exception:|went wrong|step failed|Hollow Moon is rising' -A1 "build/lanes/release-$name.log" | grep -vE '^--|^\s*at |Realms|SignedJWT|Win32Exception' | sed 's/.*\[STDOUT\]: //' | cut -c1-240 | awk '!seen[$0]++' | head -30
done
exit $code
