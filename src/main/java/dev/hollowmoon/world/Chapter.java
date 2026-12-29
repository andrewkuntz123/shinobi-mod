package dev.hollowmoon.world;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rebuilding the village: eight missions in a row, shared by everyone in the world. Each one puts a part of it back. */
public enum Chapter {
	ROAD("Clear the Road", "Break the rubble, by hand or with techniques.", "The road and the plaza", 40,
		new Task(Kind.CLEAR, 20, "Break rubble in the village"), new Task(Kind.SLAY, 3, "Defeat monsters")),
	MENDER("A Roof for the Mender", "Three people glow under the fallen houses.", "Mender, archive, kitchen", 60,
		new Task(Kind.FIND, 3, "Free trapped villagers"), new Task("Bring logs", 24, stack -> stack.is(ItemTags.LOGS))),
	SCHOOL("Back to School", "Toma wants to hear signs being made again.", "School and training yard", 80,
		new Task(Kind.PRACTICE, 12, "Cast techniques"), new Task("Bring stone or cobblestone", 32, stack -> stack.is(ItemTags.STONE_CRAFTING_MATERIALS) || stack.is(Items.STONE))),
	MARKET("Lanterns for the Market", "Nobody buys noodles in the dark.", "The lantern market", 100,
		new Task("Bring wool", 12, stack -> stack.is(ItemTags.WOOL)), new Task("Bring coal or charcoal", 16, stack -> stack.is(ItemTags.COALS))),
	GATE("The Broken Gate", "Whatever came through once can come again.", "The gate and the wall", 130,
		new Task(Kind.SLAY, 12, "Defeat monsters"), new Task("Bring stone or cobblestone", 64, stack -> stack.is(ItemTags.STONE_CRAFTING_MATERIALS) || stack.is(Items.STONE))),
	HOMES("Somebody Lives Here", "The ones who fled need a door to come back to.", "Every home on both terraces", 160,
		new Task("Bring logs", 48, stack -> stack.is(ItemTags.LOGS)), new Task("Bring glass", 16, stack -> stack.is(Items.GLASS))),
	SPIRE("Seven Tiers", "A rival village saw the spire fall. Hold the lamp.", "The Warden's Spire", 220,
		new Task(Kind.DEFEND, 1, "Win a raid"), new Task("Bring iron ingots", 16, stack -> stack.is(Items.IRON_INGOT))),
	SHARD("The Moon Over the Lake", "While the shard burns, what is in it sleeps.", "The shard and the blossoms", 320,
		new Task("Bring amethyst shards", 12, stack -> stack.is(Items.AMETHYST_SHARD)), new Task(Kind.PRACTICE, 25, "Cast techniques"));

	public enum Kind { CLEAR, SLAY, FIND, PRACTICE, BRING, DEFEND }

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

	/** The chapter being worked on, or null when there is nothing to rebuild. */
	public static Chapter at(int stage) {
		return stage < 0 || stage >= COMPLETE ? null : values()[stage];
	}
}
