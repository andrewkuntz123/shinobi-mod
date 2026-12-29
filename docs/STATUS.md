# Status

Version 0.10.0, checked 2026-12-28 on one PC (Windows 11, RTX 4080, 32 threads).

## What was tested

All tests play the real game. 19 test runs with 164 checks pass on the 0.10.0 code.

| Area | Test | What it covers |
|---|---|---|
| Techniques, chakra, dash, rank locks | `CombatTest`, `TechniqueTest` | Damage, costs, cooldowns, refusals and sound cues |
| Guard, Afterimage, combos | `DuelTest` | Blocking, perfect guard, guard break and launch |
| Hand signs, Phase Eyes, clashes, beasts | `LegacyTest` | Timing, breaking off, every eye phase, winning and losing a clash, contracts, and beasts fighting and healing |
| Bosses | `BossTest`, `PeopleTest` | Attacks land, rewards, and the rank lock on Regent Null |
| Tools, loot, menu, settings | `ToolsTest` | Recipes, thrown tools, blade finisher, drops, and real mouse clicks |
| Clans and missions | `ProgressTest`, `WildsTest` | Joining, all four bloodlines, element bonus, and slaying and scouting missions |
| Night encounters | `WildsTest` | Rogues, Stag and Bell at the right rank and weather, and none by day |
| Village and residents | `VillageTest`, `PeopleTest`, `SurvivalWorldTest` | Building, dialogue, services, and placement in three natural worlds |
| Saving | `SaveTest` | Clan, renown, mastery, mission, village and residents after a reload |
| Effects | `EffectGalleryTest` | Pictures of the techniques, checked by eye |
| Finished JAR | `tools/test_release.sh` | `CombatTest`, and two players fighting in one hosted world |

## Performance

`tools/measure_performance.sh`, 1920x1080, no frame limit, looking across the village at 18 residents:

| Scene | Average | Slowest 1% of frames |
|---|---|---|
| No effects | 2,692 fps | 0.8 ms |
| One technique at a time | 2,290 fps | 1.0 ms |
| 10 large techniques at once | 1,379 fps | 1.6 ms |
| 40 large techniques at once | 594 fps | 3.5 ms |

The world took about 1.6 ms of each 50 ms server tick. This is a fast PC, so read these as the relative cost of effects, not as what other computers will reach.

## Crash while loading

The game crashed once while loading during the 0.9.0 tests (Windows error 0xC0000005). `tools/test_startup.sh` then started it 24 times: 12 of 12 loaded with Hollow Moon, and 11 of 12 without it. The same crash happened without the mod, so it does not come from Hollow Moon. The cause is not known.

## Not tested

See [Known limitations](../README.md#known-limitations).
