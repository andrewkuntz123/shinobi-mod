package dev.hollowmoon.tutorial;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.progression.Rank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * One thing to learn by doing it. Lessons may be finished in any order; the screen shows the first one that is left and open.
 * In the text, {cast}, {next} and so on stand for whatever key the player has set.
 */
public enum Lesson {
	CLAN("First steps", "Choose a clan", "Press {scroll} and pick a clan on the Path page. Each has its own power. The choice is permanent."),
	CAST("First steps", "Cast a technique", "Press {cast}. Your hands make signs first, and the technique goes where you look when the last sign is made. It costs chakra, the blue bar."),
	NEXT("First steps", "Switch technique", "Press {next} for the next technique, or sneak and {next} for the one before. Then cast it. You can also click one on the Techniques page."),
	REST("First steps", "Recover chakra", "Chakra comes back by itself. Stand still on the ground and hold sneak to recover it three times as fast."),
	BLOODLINE("First steps", "Use your clan's power", "Press {bloodline}. It costs 30 chakra. The Kagamori open their eyes instead, and close them the same way."),

	DASH("Fighting", "Dash", "Press {dash} to dash forward. Hold back while you press it to dash away."),
	COMBO("Fighting", "Land a four-hit combo", "Hit one enemy four times in a row, letting each swing recharge. The fourth launches it. Bare hands get stronger with rank."),
	GUARD("Fighting", "Block a hit", "Hold {guard} and face the attacker. Blocking spends chakra, and with none left your guard breaks."),
	AFTERIMAGE("Fighting", "Make an afterimage", "Raise your guard just before a hit lands. It misses you, gives chakra back, and puts you behind the attacker."),
	SWAP("Fighting", "Swap with a log", "Press {swap} just before a hit. The log takes it and you appear nearby, stronger for three seconds."),
	TOOL("Fighting", "Throw a tool", "Hold a Moon Sliver or an Ink Bomb and use it. Joining a clan gives you some. Ink hides you and blinds enemies."),
	CLASH("Fighting", "Win a clash", "Aim Crescent Gale, Thornbolt or Coilwave straight at a rogue's or rival's attack. When they lock, press {cast} quickly.", Rank.LANTERN),

	WATER("Movement", "Walk on water", "Just walk onto it. It costs a little chakra. Sneak to sink."),
	CLIMB("Movement", "Run up a wall", "Hold forward against a wall and jump. You climb for up to 2.5 seconds."),
	WALL("Movement", "Run along a wall", "Sprint beside a wall and jump. Jump again to kick off."),
	LEAP("Movement", "Leap from a tree", "Stand on leaves or a log, sprint, and jump. You land softly."),

	REBUILD("The village", "Help rebuild Tsukikage", "Open {scroll}, then Village. Do what the chapter asks: pillars of light show where. Each finished chapter puts part of the village back."),
	TALK("The village", "Speak to someone", "Press {use} on a villager. Some mend wounds, sell food, give missions, or offer more once you have the rank."),
	MISSION("The village", "Finish a mission", "Take one on the Missions page. One at a time. It pays renown, and renown raises your rank."),
	RANK("The village", "Rise a rank", "Defeat monsters, finish missions and rebuild. Your rank is at the top of the Path page. New ranks open new techniques."),

	SQUAD("Mastery", "Lead a squad", "Speak to Captain Sorrel once the school stands. Suzu heals and Jiro fights. Missions pay a quarter more.", Rank.LANTERN),
	EXAM("Mastery", "Pass the exam", "Speak to Examiner Odalys. Keep a lantern lit for a minute, then win three duels. Passing raises your rank.", Rank.LANTERN),
	HUNT("Mastery", "Catch a Finger", "On the Bonds page, press Track. Follow the direction on screen and defeat the leader you find.", Rank.LANTERN),
	OWL("Mastery", "Seal the owl", "Craft a Sealing Tag from paper, moonsteel, an ink sac and a feather, and use it.", Rank.LANTERN),
	UNSEAL("Mastery", "Let the owl out", "Press {unseal} when the seal bar is full. Losing health cracks the seal. Watch the grip bar: at zero she stops listening.", Rank.LANTERN),
	BEAST("Mastery", "Call a beast", "Craft and use a contract scroll, then cast Beast Call. It fights beside you for 45 seconds.", Rank.BLADE),
	RAID("Mastery", "Win a raid", "Defend the ward lamp south of the lake. Keep the raiders away from it for three waves. They come by themselves some nights once the gate stands.", Rank.LANTERN),
	BOSS("Mastery", "Defeat a boss", "Meet the Glass Stag at night, or the Drowned Bell in the rain. Rings on the ground show where a blow will land.", Rank.BLADE),
	HOLLOWMAW("Mastery", "Defeat Hollowmaw", "Once the shard is lit, open {scroll}, then Village, and step inside. Cut stuck hooks, bait its rush into pillars, and break the hearts that feed its sun.", Rank.SHADE);

	public static final int REWARD = 5;
	public final String group;
	public final String title;
	public final String text;
	public final Rank rank;

	Lesson(String group, String title, String text) {
		this(group, title, text, Rank.INITIATE);
	}

	Lesson(String group, String title, String text, Rank rank) {
		this.group = group;
		this.title = title;
		this.text = text;
		this.rank = rank;
	}

	public String key() {
		return "lesson_" + name().toLowerCase(java.util.Locale.ROOT);
	}

	public boolean learned(ShinobiData data) {
		return data.masteryOf(key()) > 0;
	}

	public boolean open(ShinobiData data) {
		return data.rank().atLeast(rank) && (this != BLOODLINE || data.clan() != Clan.NONE);
	}

	/** The next lesson to show, or null when there is none for this rank. */
	public static Lesson next(ShinobiData data) {
		for (Lesson lesson : values()) {
			if (!lesson.learned(data) && lesson.open(data)) {
				return lesson;
			}
		}
		return null;
	}

	/** Ticks off, without a word, what a returning player clearly knows already. */
	public static void catchUp(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		ShinobiData next = data;
		for (Lesson lesson : values()) {
			boolean known = switch (lesson) {
				case CLAN -> data.clan() != Clan.NONE;
				case CAST -> dev.hollowmoon.jutsu.JutsuRegistry.all().stream().anyMatch(jutsu -> data.masteryOf(jutsu.id()) > 0);
				case NEXT -> dev.hollowmoon.jutsu.JutsuRegistry.all().stream().filter(jutsu -> data.masteryOf(jutsu.id()) > 0).count() > 1;
				case RANK -> data.rank() != Rank.INITIATE;
				case SQUAD -> data.masteryOf(dev.hollowmoon.squad.Squad.KEY) > 0;
				case EXAM -> data.masteryOf("exams") > 0;
				case OWL -> data.masteryOf(dev.hollowmoon.seal.Vessel.KEY) > 0;
				case HUNT -> dev.hollowmoon.world.Finger.values()[0].caught(data);
				default -> false;
			};
			if (known && !lesson.learned(data)) {
				next = next.with(lesson.key(), 1);
			}
		}
		if (next != data) {
			next.save(player);
		}
	}

	/** Ticks this lesson off the first time it happens, and pays a little renown. */
	public void done(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (learned(data)) {
			return;
		}
		data.practised(key()).save(player);
		player.sendSystemMessage(Component.literal("Lesson learned: " + title + " (+" + REWARD + " renown)").withStyle(ChatFormatting.GREEN));
		Progression.award(player, REWARD);
	}
}
