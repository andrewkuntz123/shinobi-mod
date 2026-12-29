# Status

Version 0.11.0, checked 2026-12-28 on one PC (Windows 11, RTX 4080, 32 threads).

## What was tested

All tests play the real game. 41 test runs with 324 checks pass. After the last change, to the Drowned Bell's attacks, only `BossTest` (eight times), `WildsTest` and the finished JAR were run again.

| Area | Test | What it covers |
|---|---|---|
| Techniques, chakra, dash, rank locks | `CombatTest`, `TechniqueTest` | Damage, costs, cooldowns, refusals and sound cues |
| Guard, Afterimage, combos | `DuelTest` | Blocking, perfect guard, guard break and launch |
| Hand signs, Phase Eyes, clashes, beasts | `LegacyTest` | Timing, breaking off, every eye phase, winning and losing a clash, contracts, and beasts fighting and healing |
| Movement and Log Swap | `StrideTest` | Real key presses: walking on water and sinking, climbing, running along and kicking off walls, leaping, swapping, and what each costs |
| The sealed owl | `OwlTest` | Sealing, mantle, letting loose, her three attacks, grip, losing control and recovery |
| Rivals, hunts, raids | `RivalTest` | All five schools, the Five Fingers in order, and a raid won and a raid lost in the real village |
| Squad and exam | `SquadTest` | Teammates fighting, healing, falling and returning, lessons, the whole exam, and failing it |
| Large techniques | `GrandGalleryTest` | Rank lock and damage of all five, and pictures of every new effect, checked by eye |
| Bosses | `BossTest`, `PeopleTest` | Attacks land, rewards, and the rank lock on Regent Null |
| Tools, loot, menu, settings | `ToolsTest` | Recipes, thrown tools, blade finisher, drops, and real mouse clicks |
| Clans and missions | `ProgressTest`, `WildsTest` | Joining, all four bloodlines, element bonus, and slaying and scouting missions |
| Night encounters | `WildsTest` | Rogues, Stag and Bell at the right rank and weather, and none by day |
| Village and residents | `VillageTest`, `PeopleTest`, `SurvivalWorldTest` | Building, dialogue, services, and placement in eight natural worlds |
| Saving | `SaveTest` | Clan, renown, mastery, mission, village, residents, owl, squad and hunt after a reload |
| Older worlds | `UpgradeTest` | A world saved by the real 0.10.0 opens, keeps its progress and gains the two new residents |
| Effects | `EffectGalleryTest` | Pictures of the techniques, checked by eye |
| Finished JAR | `tools/test_release.sh` | `CombatTest`, and two players in one hosted world: fighting, and seeing each other's owl and wall running |

## Performance

`tools/measure_performance.sh`, 1920x1080, no frame limit, looking across the village at 20 residents:

| Scene | Average | Slowest 1% of frames |
|---|---|---|
| No effects | 2,693 fps | 0.7 ms |
| One technique at a time | 2,306 fps | 1.0 ms |
| 10 large techniques at once | 1,201 fps | 1.8 ms |
| 40 large techniques at once | 459 fps | 4.1 ms |

The last two rows are lower than in 0.10.0 because the test now includes the new, heavier techniques. The owl was not measured. The world took about 1.6 ms of each 50 ms server tick. This is a fast PC, so read these as the relative cost of effects, not as what other computers will reach.

## Crash while loading

The game crashed once while loading during the 0.9.0 tests (Windows error 0xC0000005). `tools/test_startup.sh` then started it 24 times: 12 of 12 loaded with Hollow Moon, and 11 of 12 without it. The same crash happened without the mod, so it does not come from Hollow Moon. The cause is not known.

## Not tested

See [Known limitations](../README.md#known-limitations).
