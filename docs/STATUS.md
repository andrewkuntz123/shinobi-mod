# Status

States: Planned, In development, Implemented, Tested, Complete.

| System | State |
|---|---|
| Project setup | Tested |
| Effects engine and shaders | Tested (5 techniques; Thornbolt core still too bright) |
| Chakra and techniques | Tested (5 techniques with cost, cooldown and rank locks) |
| Combat | In development (technique damage and dash tested; combos, guard, weapons planned) |
| Bloodlines | In development (joining and Ironblood tested; the other three powers coded, only their visuals checked) |
| Ranks and missions | Tested (ranks, 7 missions; scouting goal coded but untested) |
| UI | In development (HUD and Shinobi Scroll in-game; menu clicks untested) |
| Village and world | In development (Tsukikage builds and was inspected in a flat world; automatic placement on natural terrain tested on three seeds) |
| NPCs and bosses | In development (9 residents, rogues and the Glass Stag tested; two more bosses planned) |
| Release | Planned (interim README written) |

## Log
- 2026-12-28: Chose Fabric for Minecraft 26.4.1. Created the project and design docs.
- 2026-12-28: Custom chakra shader, effects engine and screen shake. Five techniques play in Minecraft 26.4.1 through /hmfx, captured by an automated in-game test. They have no damage or chakra cost yet.
- 2026-12-28: Server-side chakra, techniques, ranks, dash, keybinds and HUD. 14 in-game combat checks pass. Multiplayer with two players is untested.
- 2026-12-28: Four clans with bloodline powers, seven missions and the Shinobi Scroll menu. 12 in-game checks pass.
- 2026-12-28: Tsukikage, a 140-block-wide village, built in 28 ticks in-game. Placed automatically only in new worlds, or with /tsukikage build.
- 2026-12-28: Residents with dialogue and services, Ashen Hand rogues, the Glass Stag boss and night encounters. 5 in-game checks pass; the random night encounters are untested.
- 2026-12-28: Gate road rebuilt after a random world left it blocked by a cliff. Now checked on three fixed seeds, run side by side with `tools/test.sh`. Graphics settings file added (`config/hollowmoon-visuals.json`); only loading and defaults have been exercised.
