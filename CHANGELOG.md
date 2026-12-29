# Changelog

## 0.14.0 (2026-12-29)

- **Tsukikage is six times as large.** 340 blocks across instead of 140, on three terraces, with canals and waterfalls, more than 130 homes, a wall with 16 towers you can climb, an eleven-tier spire, a larger school and arena, kitchens, a bathhouse, a forge, a teahouse, a shrine and one very old tree
- **72 residents** instead of 20, with four new trades
- **The night of the attack, remade:** over a minute long, with a Hollowmaw twice the size. The village fights back, the beast leaps across the lake, and its breath is drawn over the roofs until it cuts the spire. The ruin now spreads outward from each blow
- **Twelve rebuilding chapters** instead of eight, with new things to do: light braziers and watch fires, break moon splinters out of the dry canals, find lost pages. Pillars of light show where
- In a new world, a black screen shows how far the village is while it is raised
- In a single-player world, the scene lends you a longer render distance and gives your own back afterwards

Changed:

- Rebuilding asks for more, and pays more renown
- New worlds start you just inside the village gate, and dying without a bed brings you back there
- `/tsukikage build` now replaces everything within about 200 blocks

Worlds from before 0.14 keep their smaller village. If it was still in ruins, it is finished when you open the world. `/tsukikage ruin` and `/tsukikage attack` need a large one.

## 0.13.0 (2026-12-29)

- **Hollowmaw is now a boss.** Once Tsukikage is rebuilt, a Shade can step into the shard and fight it inside the moon: three phases, eight attacks with marks on the ground, and three ways to open it up (cut its stuck tail hooks, bait its rush into a pillar, break the hearts of its black sun)
- **A new place:** the inside of the moon, with low gravity, crystal pillars that shield you and a broken sky
- **Falling there does not kill you.** You are thrown out with everything you carried
- **Hollow Breath,** a new technique that only Hollowmaw can teach you. That makes 15
- Friends can join while the fight lasts, and it gets tougher with more players
- A 29th lesson, and the command `/tsukikage moon`

Worlds from 0.11.0 and 0.12.0 were opened in this version, and the shard opens in both. Back up your world first anyway.

## 0.12.0 (2026-12-28)

- **The night of the attack:** a cutscene in which Hollowmaw, a giant many-tailed beast, comes through the moon and tears the village down. In a new world it is real, and the village falls as you watch. Press any key twice to skip
- **Rebuilding:** new worlds start with Tsukikage in ruins. Eight chapters of missions put it back piece by piece, and its people return as you go
- **Lessons:** 28 hands-on lessons for every system, one at a time on screen, all readable on a new Guide page
- **Rank:** your rank and progress now lead the first page of the scroll (J)
- **Commands:** `/shinobi` teaches techniques and changes rank, renown, mastery, clan, chakra, beast, owl, squad and lessons. `/tsukikage` can now ruin, rebuild and replay the attack
- A Village page in the scroll

Changed:

- A technique never costs more than your full chakra, so a taught high-rank technique can be cast at any rank
- In new worlds, the squad captain and the examiner arrive with the third chapter, and raids start after the fifth

A 0.11.0 world was opened in this version. It kept its progress and its finished village. Back up your world first anyway.

## 0.11.0 (2026-12-28)

- **The sealed owl:** a Sealing Tag binds Nagihane inside you. Damage cracks the seal, first into a feather mantle and then into the full owl, with three attacks and the risk of losing control
- **Movement:** water walking, running up and along walls, tree leaping, and Log Swap
- **Squad and exam:** two teammates, a captain who teaches, and a promotion exam with a survival stage and three duels
- **Rivals:** four schools from two rival villages, raids on Tsukikage, and the Five Fingers of the Ashen Hand to hunt down
- **Five large techniques:** Heaven's Pinwheel, Sunken Cathedral, Stone Sundial, Stitched Sky and Kiln Sun
- A Bonds page in the scroll, and two new residents, who also move into villages built by 0.10.0

Fixed:

- The village's gate road could end in a drop too high to climb back up
- The Drowned Bell could repeat its undertow from too far away to hurt anyone
- The gate could face open sea. New worlds now avoid this when choosing where to build

A 0.10.0 world was opened in this version and kept its progress. Back up your world first anyway.

## 0.10.0 (2026-12-28)

- Animated hand signs before every technique, in first and third person. They get faster with practice, and guarding breaks them off
- A fifth clan, the Kagamori, with Phase Eyes that grow through four phases
- Beast Call and two contract scrolls: the Gate Pangolin and the Lantern Moth
- Clashes when two aimed techniques meet head-on
- Speed lines, impact frames and boss introductions, with a setting to turn them off
- Bosses can now hurt summoned beasts

Worlds and characters from 0.9.0 are meant to carry over, but this has not been tested. Techniques now take effect slightly later than in 0.9.0, because of the signs.

## 0.9.0 (2026-12-28)

First release, for Minecraft 26.4.1 on Fabric.

- Eight techniques across six elements, with chakra, cooldowns, rank locks and mastery
- Guard, perfect guard (Afterimage), four-hit combos and dash
- Four clans with bloodline powers, five ranks and seven missions
- Tsukikage, a village with 18 residents, built automatically in new worlds
- Ashen Hand rogues and three bosses: the Glass Stag, the Drowned Bell and Regent Null
- Moon Slivers, Ink Bombs, Moonsteel and the Crescent Blade
- Custom shader effects, sound cues, chakra panel, Shinobi Scroll menu and in-game settings

Fixed before release:

- Techniques that hit several times lost the damage of every hit after the first
- In thin superflat worlds, the village lake had no floor and swimmers fell out of the world
- The village road could end at a cliff
