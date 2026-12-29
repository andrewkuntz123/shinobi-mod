package dev.hollowmoon.world;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rebuilding the village: twelve missions in a row, shared by everyone in the world. Each one puts a part of it back. */
public enum Chapter {
	ROAD("Clear the Road", "The lamps on the road are out. Light them again.", "Avenues, streets, lamps", 60,
		new Task(Kind.LIGHT, 8, "Light the road braziers"), new Task(Kind.CLEAR, 40, "Break rubble in the village")),
	MENDER("A Roof for the Mender", "Six people glow under the fallen houses.", "The Mender's House", 80,
		new Task(Kind.FIND, 6, "Free trapped villagers"), new Task("Bring logs", 32, stack -> stack.is(ItemTags.LOGS))),
	CANALS("Let the Water Through", "Moon splinters choke the canals. They are not empty.", "Canals and waterfalls", 90,
		new Task(Kind.SPLINTER, 6, "Break the moon splinters"), new Task("Bring stone or cobblestone", 48, Chapter::stone)),
	SCHOOL("Back to School", "Toma wants to hear signs being made again.", "School and arena", 100,
		new Task(Kind.PRACTICE, 20, "Cast techniques"), new Task("Bring stone or cobblestone", 64, Chapter::stone)),
	MARKET("Lanterns for the Market", "Twenty-seven stalls, and not one lamp between them.", "Market and red arches", 110,
		new Task("Bring wool", 24, stack -> stack.is(ItemTags.WOOL)), new Task("Bring coal or charcoal", 24, stack -> stack.is(ItemTags.COALS))),
	STEAM("Steam and Sesame", "Bram has a pot. He needs something to put in it.", "Kitchens and bathhouse", 120,
		new Task("Bring food of any kind", 24, stack -> stack.has(DataComponents.FOOD)), new Task(Kind.SLAY, 10, "Defeat monsters")),
	ARCHIVE("Names in the Ash", "Nettle's pages blew away. Every page is somebody.", "Archive, teahouse, shrine", 140,
		new Task(Kind.PAGE, 8, "Find the lost pages"), new Task("Bring paper", 16, stack -> stack.is(Items.PAPER))),
	LOWER("Somebody Lives Here", "The ones who fled need a door to come back to.", "Lower homes and the forge", 160,
		new Task("Bring logs", 96, stack -> stack.is(ItemTags.LOGS)), new Task("Bring glass", 32, stack -> stack.is(Items.GLASS))),
	GATE("The Broken Gate", "Whatever came through once can come again.", "Gate, wall, 16 towers", 180,
		new Task(Kind.SLAY, 20, "Defeat monsters"), new Task("Bring stone or cobblestone", 128, Chapter::stone)),
	UPPER("Eyes on the Wall", "No one sleeps under a wall that nobody watches.", "Upper homes, watch fires", 200,
		new Task(Kind.LIGHT, 8, "Light the watch fires on the towers"), new Task("Bring logs", 128, stack -> stack.is(ItemTags.LOGS))),
	SPIRE("Eleven Tiers", "A rival village saw the spire fall. Hold the lamp.", "The Warden's Spire", 260,
		new Task(Kind.DEFEND, 1, "Win a raid"), new Task("Bring iron ingots", 32, stack -> stack.is(Items.IRON_INGOT))),
	SHARD("The Moon Over the Lake", "While the shard burns, what is in it sleeps.", "The shard, all blossoms", 360,
		new Task("Bring amethyst shards", 24, stack -> stack.is(Items.AMETHYST_SHARD)), new Task(Kind.PRACTICE, 40, "Cast techniques"));

	/** LIGHT, SPLINTER, PAGE and FIND are done at marked places, see {@link Errands}. */
	public enum Kind { CLEAR, SLAY, FIND, PRACTICE, BRING, DEFEND, LIGHT, SPLINTER, PAGE }

	public record Task(Kind kind, int amount, String text, Predicate<ItemStack> wanted) {
		Task(Kind kind, int amount, String text) {
			this(kind, amount, text, stack -> false);
		}

		Task(String text, int amount, Predicate<ItemStack> wanted) {
			this(Kind.BRING, amount, text, wanted);
		}
	}

	/** The village stands, but the beast has not come yet. */
	public static final int BEFORE = -1;
	public static final int COMPLETE = values().length;

	public final String title;
	public final String brief;
	public final String restores;
	public final int renown;
	public final List<Task> tasks;

	Chapter(String title, String brief, String restores, int renown, Task... tasks) {
		this.title = title;
		this.brief = brief;
		this.restores = restores;
		this.renown = renown;
		this.tasks = List.of(tasks);
	}

	private static boolean stone(ItemStack stack) {
		return stack.is(ItemTags.STONE_CRAFTING_MATERIALS) || stack.is(Items.STONE);
	}

	/** The chapter being worked on, or null when there is nothing to rebuild. */
	public static Chapter at(int stage) {
		return stage < 0 || stage >= COMPLETE ? null : values()[stage];
	}
}
