# Hollow Moon: Shinobi Legacy

A shinobi adventure mod for Minecraft: chakra combat with custom shader effects, animated hand signs, wall running, clans with bloodline powers, an owl spirit sealed inside you, a squad, rival villages, four bosses, and a village under a broken moon that you watch fall and then rebuild. It is inspired by ninja anime, but the world, characters, techniques and art are original.

![Tsukikage, the village under the moon shard](docs/images/village.png)

| Hollowmaw attacks the village | The morning after |
|---|---|
| ![Hollowmaw attacks the village](docs/images/hollowmaw.png) | ![The ruined village](docs/images/ruins.png) |
| **Hollowmaw's breath** | **Rebuilding the market** |
| ![Hollowmaw's breath](docs/images/hollowmaw-breath.png) | ![Rebuilding the market](docs/images/rebuilding.png) |
| **Fighting Hollowmaw inside the moon** | **Its black sun** |
| ![Fighting Hollowmaw inside the moon](docs/images/hollowmaw-fight.png) | ![Its black sun](docs/images/hollowmaw-sun.png) |
| **Nagihane, the sealed owl** | **Kiln Sun** |
| ![Nagihane, the sealed owl](docs/images/nagihane.png) | ![Kiln Sun](docs/images/kiln-sun.png) |
| **Stitched Sky** | **Sunken Cathedral** |
| ![Stitched Sky](docs/images/stitched-sky.png) | ![Sunken Cathedral](docs/images/sunken-cathedral.png) |
| **Stone Sundial** | **Heaven's Pinwheel** |
| ![Stone Sundial](docs/images/stone-sundial.png) | ![Heaven's Pinwheel](docs/images/heavens-pinwheel.png) |
| **Lantern Colossus** | **Moonfall** |
| ![Lantern Colossus](docs/images/lantern-colossus.png) | ![Moonfall](docs/images/moonfall.png) |
| **Basalt Crown** | **Cinder Bloom** |
| ![Basalt Crown](docs/images/basalt-crown.png) | ![Cinder Bloom](docs/images/cinder-bloom.png) |
| **Hand signs** | **Phase Eyes** |
| ![Hand signs](docs/images/hand-signs.png) | ![Phase Eyes](docs/images/phase-eyes.png) |
| **The Gate Pangolin** | **A clash** |
| ![The Gate Pangolin](docs/images/gate-pangolin.png) | ![A clash](docs/images/clash.png) |
| **The Glass Stag** | **Regent Null** |
| ![The Glass Stag](docs/images/glass-stag.png) | ![Regent Null](docs/images/regent-null.png) |

> **Version 0.14.0.** Everything described here is in the game. It is not called 1.0 yet because some things have not been tried, such as a dedicated server. See [Known limitations](#known-limitations).

## Install

You need Minecraft: Java Edition **26.4.1**, **Fabric Loader** 0.20.1 or newer, and **Fabric API** 0.170.1+26.4.1 or newer. No other mods are needed.

**CurseForge app**

1. Create a custom profile with Minecraft 26.4.1 and Fabric.
2. In the profile, add **Fabric API** from the mod list.
3. Open the profile's folder and put `hollowmoon-fabric-26.4.1-0.14.0.jar` in `mods`.
4. Press Play.

**Fabric without CurseForge**

1. Install Fabric for 26.4.1 with the [Fabric installer](https://fabricmc.net/use/installer/).
2. Put the Fabric API JAR and the Hollow Moon JAR in `.minecraft/mods`.
3. Start the Fabric profile. (The Minecraft launcher supplies Java 25 itself.)

For multiplayer, the server and every player need both JARs.

## First steps

1. Create a **new** world with structures turned on. The village, Tsukikage, builds itself near spawn.
2. Watch the night it fell. The village is raised first, behind a black screen that shows how far it is. The scene then lasts a little over a minute. Press any key twice to skip it. You wake at the south gate, in the ruins.
3. Press **J** to choose a clan. The choice is permanent, and you get 24 Moon Slivers and 4 Ink Bombs. The **Path** page also shows your rank.
4. Follow the lesson panel under the chakra bar. It teaches one thing at a time.
5. Press **J** and open **Village** to start rebuilding.

**Worlds from before 0.14** keep their smaller village, whole and working. If you were still rebuilding it, it is finished for you when you open the world. The new missions and the attack scene need the large village: an operator can run `/tsukikage build` to raise one where they stand. Building replaces everything within about 200 blocks, plus a road to the south, so back up the world first.

## Rebuilding Tsukikage

A beast with several tails, **Hollowmaw**, came through the moon and tore the village down. Five people are left. Twelve chapters put it back, and each one raises its part of the village in front of you and brings its people home. Everyone on a server works on the same chapter.

| Chapter | What it takes | What returns |
|---|---|---|
| 1. Clear the Road | Light 8 road braziers, break 40 rubble | Avenues, streets and lamps |
| 2. A Roof for the Mender | Free 6 trapped villagers, bring 32 logs | The Mender's House |
| 3. Let the Water Through | Break 6 moon splinters in the dry canals, bring 48 stone | Canals and waterfalls |
| 4. Back to School | Cast 20 techniques, bring 64 stone | Sign School and arena, squad and exam |
| 5. Lanterns for the Market | Bring 24 wool and 24 coal | The market and the red arches |
| 6. Steam and Sesame | Bring 24 food, defeat 10 monsters | Kitchens and bathhouse |
| 7. Names in the Ash | Find 8 lost pages, bring 16 paper | Archive, teahouse and shrine |
| 8. Somebody Lives Here | Bring 96 logs and 32 glass | The lower homes and the forge |
| 9. The Broken Gate | Defeat 20 monsters, bring 128 stone | Gate, wall and 16 towers. Raids can come from now on |
| 10. Eyes on the Wall | Light 8 watch fires on the towers, bring 128 logs | The upper homes, and the last villagers |
| 11. Eleven Tiers | Win a raid, bring 32 iron ingots | The Warden's Spire |
| 12. The Moon Over the Lake | Bring 24 amethyst shards, cast 40 techniques | The shard and the blossoms |

**Pillars of light** show where something waits: gold for fires, violet for splinters, white for pages, green for people. Use a brazier or a page with your hand. Splinters have to be broken, and something may climb out. Techniques light braziers and break splinters too.

Hand over materials on the Village page or by speaking to a resident, while you are in the village. On Peaceful, tasks that need fighting are skipped. Rebuilding replaces blocks where the old buildings stood, but never a container with something in it.

## Hollowmaw, inside the moon

The final boss. Once the village is rebuilt and you are a **Shade**, stand in the village, press **J**, open **Village** and choose **Enter the shard**. The fight takes place inside the moon, where you jump higher and fall softly. Anyone else in the village can follow until it is decided. More players make it tougher.

Red on the ground marks where a blow will land.

| It does this | You do this |
|---|---|
| Rakes everything in front of it | Step out of the marked cone |
| Slams its tails and sends out a ring | Jump the ring |
| Stabs with its tail hooks, one after another | Keep moving. The last hook sticks in the stone: **cut it** and it loses a tail |
| Rushes along a marked lane | Stand behind a pillar, then step aside. **Hitting a pillar stuns it** |
| Leaps on you, from the second phase | Leave the circle, then jump the ring |
| Sweeps its breath across the arena, from the second phase | Hide behind a pillar, or right under its chin. The pillar falls afterwards |
| Pulls down pieces of the sky, from the second phase | Leave the small circles |
| Gathers a **black sun**, in the third phase | **Break the three hearts** that feed it within 19 seconds, and the sun falls on Hollowmaw. If you are too late, hide behind a pillar |

While it is down or stuck, it takes half as much damage again.

- **If you fall,** the shard throws you out alive with everything you carried. You can go back in once the fight is over. If nobody is left, Hollowmaw is whole again next time.
- **If you win,** you get 1,500 renown, 4 moonsteel ingots and its own technique, **Hollow Breath**. Players who fell get 500 renown if the others win. You can fight it again.
- You cannot dig or place blocks in there. If you quit in the middle, you come back where you went in.

## Lessons

29 short lessons cover every system, from the first technique to letting the owl out. Each is ticked off when you do the thing it describes, and pays 5 renown. Read any of them on the **Guide** page. The panel can be hidden in Settings.

## Controls

| Key | Action |
|---|---|
| R | Cast the selected technique. In a clash, press it quickly to push |
| G | Next technique (sneak + G for the previous one) |
| X | Guard (hold) |
| Left Alt | Dash (hold back to dash backward) |
| V | Use your clan's bloodline power (Kagamori: open or close the eyes; sneak + V for Standstill) |
| Z | Log Swap |
| B | Unseal the owl, or fold it away |
| J | Open the Shinobi Scroll: rank, clan, techniques, missions, village, bonds, guide and settings |
| Sneak | Recover chakra faster while standing on the ground |

Keys can be changed in Minecraft's Controls screen.

## Movement

All of it costs chakra.

| Move | How |
|---|---|
| Walk on water | Just walk. Sneak to sink |
| Run up a wall | Hold forward and jump against it, for up to 2.5 seconds |
| Run along a wall | Jump beside it while sprinting. Jump again to kick off |
| Tree leap | Sprint and jump from leaves or logs. You land softly |
| Log Swap | Press Z just before a hit. A log takes it, and you appear a few blocks away with a short burst of strength. If nothing hits you within 1.5 seconds, half the chakra returns |

## Combat

- **Hand signs:** every technique starts with two to five signs. Your aim is read when the last one is made. Practice makes them up to 60% faster. Raising your guard breaks them off and returns half the chakra.
- **Clashes:** when your Crescent Gale, Thornbolt or Coilwave meets a rogue's lance or another player's technique head-on, the two lock together. Press R quickly to push. The loser takes the whole blast.
- **Combos:** four quick hits make a chain, and the fourth launches the target. Bare hands get stronger with rank.
- **Guard:** blocks attacks from the front and spends chakra. With no chakra left, your guard breaks.
- **Afterimage:** raise your guard just before a hit lands. You take no damage, regain chakra and appear behind the attacker.

### Techniques

| Technique | Element | Rank needed | Chakra | What it does |
|---|---|---|---|---|
| Crescent Gale | Gale | Initiate | 18 | Flying blade of wind |
| Thornbolt | Volt | Initiate | 26 | Lightning strike |
| Coilwave | Tide | Lantern | 32 | Wave that drags enemies |
| Cinder Bloom | Ember | Lantern | 42 | Exploding flower of fire |
| Basalt Crown | Stone | Blade | 60 | Ring of stone that shields you, then bursts |
| Ink Doubles | Hollow | Blade | 55 | Ink copies repeat your techniques at 40% power |
| Moonfall | Hollow | Blade | 85 | Pulls down a piece of the moon |
| Beast Call | Hollow | Blade | 90 | Summons the beast you have a contract with for 45 seconds |
| Lantern Colossus | Hollow | Shade | 150 | Summons a giant that slams the ground |
| Heaven's Pinwheel | Gale | Blade | 70 | A house-sized wheel of wind rolls forward and carries enemies along |
| Sunken Cathedral | Tide | Blade | 75 | Pillars of water pull enemies in, close into a vault and collapse |
| Stone Sundial | Stone | Shade | 100 | Twelve standing stones fall one by one, then the centre stone drops |
| Stitched Sky | Volt | Shade | 110 | Lightning sews the clouds to the ground in 14 stitches, then pulls tight |
| Kiln Sun | Ember | Shade | 120 | A small sun burns everything below it, cracks and explodes |
| Hollow Breath | Hollow | Defeat Hollowmaw | 140 | A beam that follows your aim for a second and a half, then bursts |

Techniques get stronger with your rank and with practice.

### Tools

| Item | How to get it | Use |
|---|---|---|
| Moon Sliver | Iron ingot + amethyst shard (makes 8) | Throwing blade; damage grows with rank |
| Ink Bomb | Paper + ink sac + gunpowder (makes 3) | Blinds and slows enemies, hides you if you are close. Bosses see through it |
| Moonsteel Ingot | Dropped by bosses | Crafting |
| Crescent Blade | 2 moonsteel ingots + stick | Sword; the fourth hit of a combo also releases a Crescent Gale |

### Beasts

Sign a contract scroll by using it, at Blade rank or above. You can hold one contract at a time, and signing another replaces it.

| Beast | Scroll recipe | What it does |
|---|---|---|
| The Gate Pangolin | Paper + moonsteel ingot + ink sac + iron block | Tough. Fights up close and rolls through crowds |
| The Lantern Moth | Paper + moonsteel ingot + ink sac + glowstone | Flies. Drops burning dust and heals you |

## Nagihane, the sealed owl

Use a **Sealing Tag** (paper + moonsteel ingot + ink sac + feather, or your first exam pass) at Lantern rank or above. The owl under the moon is then sealed inside you for good.

1. **The mantle:** losing health cracks the seal. Partly cracked, it leaks a cloak of feathers that makes you stronger and faster.
2. **Loose:** once the seal is fully cracked, press B, or fall near death, and the whole owl comes out. She has three attacks of her own on R and G: Talon Fall, Thousand Feathers and Hush.
3. **Grip:** holding her wears down your grip, and so do her attacks and any damage you take. Kneel (sneak) to steady it. At zero she flies on her own for six seconds and attacks whatever is nearest, **friends included**. Then you wake up exhausted.

## Squad and exam

Both of them come back with the school, in the fourth rebuilding chapter.

- **Captain Sorrel Vane** gives you a squad from Lantern rank: Suzu Arden, who heals, and Jiro Fenn, who fights with a hammer. A teammate who falls returns after a minute. Missions pay 25% more with a squad, and the captain teaches one lesson a day.
- **Examiner Odalys Crane** runs the promotion exam. First keep a lantern lit for a minute while others try to put it out. Then win three one-on-one duels without your squad. Passing raises you a full rank. Losing never kills you, but you must wait a minute to try again.

## Clans and ranks

Each clan has a bloodline power. The first four also deal 20% more damage with one element.

| Clan | Element | Bloodline power |
|---|---|---|
| Asagiri | Tide | Reveals nearby enemies and speeds you up |
| Kurogane | Stone | Hardens your skin against damage |
| Hoshikawa | Volt | Launches you toward where you aim |
| Yorukaze | Hollow | Turns you invisible and stronger, best in the dark |
| Kagamori | None | Phase Eyes, which stay open while your chakra lasts and grow as you fight |

**Phase Eyes** grow when you cast, defeat monsters or guard perfectly with them open. Each phase keeps the powers before it.

| Phase | Growth | Power |
|---|---|---|
| Crescent | 0 | See where moving enemies will be, and get more time for a perfect guard |
| Half | 15 | One hit every 6 seconds passes through you |
| Full | 50 | Standstill: enemies in front of you are held for 2.5 seconds |
| Eclipse | 120 | Hand signs take half the time and techniques hit 25% harder |

Ranks: Initiate (0 renown), Lantern (120), Blade (450), Shade (1,200), Eclipse (3,000).

## The world

- **Tsukikage:** a walled village 340 blocks across, on three terraces around a crater lake, with canals, waterfalls, more than 130 homes and 72 residents once it is rebuilt. Some offer missions, healing, food, a squad or the exam.
- **Rival villages:** patrols from Shiosato (Mistblades and Needlecallers) and Tetsuhana (Ironflowers and Kilnbreathers) can find you at night from Lantern rank. Each school fights in its own way.
- **Raids:** some nights a rival village attacks Tsukikage while you are there, once its gate stands. Hold the ward lamp on the square inside the gate through three waves.
- **The Five Fingers** lead the Ashen Hand. Open **Bonds** in the scroll and press Track to hunt them, one after another.
- **Ashen Hand rogues** can ambush you at night from Lantern rank.
- **The Glass Stag** can appear at night from Blade rank, outside the village.
- **The Drowned Bell** takes the Stag's place on rainy nights.
- **Regent Null** is called by reading the struck name with Old Nettle once you reach Shade.
- **Hollowmaw** waits inside the shard over the lake once the village is rebuilt. See [Hollowmaw, inside the moon](#hollowmaw-inside-the-moon).

## Commands

For operators, or in a single-player world with cheats on. Add player names or `@a` at the end to change someone else. Tab completes every name.

| Command | Effect |
|---|---|
| `/shinobi learn <jutsu>` or `learn all` | Teaches a technique, whatever your rank |
| `/shinobi forget <jutsu>` or `forget all` | Takes back what `learn` taught |
| `/shinobi mastery <jutsu> <0-100>` | Sets practice |
| `/shinobi rank up`, `rank down`, `rank set <rank>` | Changes rank |
| `/shinobi renown <amount>` | Adds renown |
| `/shinobi chakra` | Fills chakra and readies every technique |
| `/shinobi clan <clan>` | Changes clan |
| `/shinobi beast <beast>` | Sets the contract, or `none` |
| `/shinobi owl seal`, `crack`, `remove` | Controls the sealed owl |
| `/shinobi squad join`, `leave` | Controls the squad |
| `/shinobi lessons restart`, `finish` | Resets or completes the lessons |
| `/shinobi show` | Shows a player's progress |
| `/tsukikage ruin` | Knocks the village down and starts the rebuilding from chapter 1. Needs a village from 0.14 or later |
| `/tsukikage rebuild` | Completes the current chapter |
| `/tsukikage attack` | Plays the attack again. Nothing is broken. Needs a village from 0.14 or later |
| `/tsukikage build`, `raid` | Builds a village where you stand, starts a raid |
| `/tsukikage moon` | Takes you into the fight with Hollowmaw, whatever your rank, even without a village |
| `/tsukikage where` | Shows where the village is. Everyone can use it |

## Settings

Press **J** and open **Settings** for screen shake, effect distance, effects at once, flashes and streaks, the chakra and lesson panels, and three presets. Technique volume follows Minecraft's Players slider. [docs/CONFIGURATION.md](docs/CONFIGURATION.md) has the details and commands.

> **Flashing images:** heavy hits flash the screen black and white for a moment. Turn off **Flashes and streaks** in Settings if that could affect you. Techniques themselves are still bright, and so are the attack scene, which you can skip, and the fight with Hollowmaw.

## Known limitations

**Not tested yet**

- A dedicated server. Two players in one hosted world were tested; on a dedicated server, only loading the mod was.
- The CurseForge app itself. The released JAR was tested in a normal Fabric setup with only Fabric API.
- How the sounds come across. They all load and play, but nobody has judged them by ear.
- How the movement, clashes, eyes, beasts, owl, squad, exam, rivals, raids and rebuilding feel and balance for real players.
- How hard the bosses are for real players, Hollowmaw above all, and long survival playthroughs.
- Computers slower than the test PC, other shader or rendering mods, macOS and Linux.

**Known issues**

- On the test PC, Minecraft sometimes crashes while loading, with or without this mod. Starting it again works.
- Minecraft uses X for loading saved toolbars in creative mode, the same key as Guard. Change one of them if you use both.
- The land around the village is levelled in steps down or up to the terrain outside. On steep ground these steps are plain to see.
- The village is larger than a short render distance can show. The attack scene lengthens yours for its duration only in single-player worlds.
- Regent Null can block your view when he stands right next to you.
- Players who join while the attack scene is playing do not see it. They arrive in the ruins.
- With a short render distance, the sky inside the moon is empty. It was empty at 5 chunks and fully there at 12.
- Many large techniques in the same spot wash out to white. Lower **Effects at once** if it bothers you.

## More

| Document | Contents |
|---|---|
| [CHANGELOG.md](CHANGELOG.md) | What changed in each version |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | Settings and commands |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Building, testing and adding content |
| [docs/STATUS.md](docs/STATUS.md) | What was tested, how, and the results |
| [docs/DESIGN.md](docs/DESIGN.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | World, art direction and technical decisions |

## License

All rights reserved. This is a fan-made mod, not affiliated with Mojang or Microsoft.
