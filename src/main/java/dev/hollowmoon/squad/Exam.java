package dev.hollowmoon.squad;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Style;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.world.Town;
import dev.hollowmoon.world.WorldSetup;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The promotion exam. First the Long Wick: keep a lantern burning for a minute while others try to put it out. Then three
 * duels, one at a time. Nobody dies in it, and passing raises the examinee to the next rank at once.
 */
public final class Exam {
	public static final int WICK_TICKS = 1200;
	private static final int REST = 60;
	private static final double ARENA = 34;
	private static final String[] CANDIDATES = {"Perrin of the Reeds", "Ysolde Marsh", "Tamsin Vale", "Corvin Ash", "Bracken Holt"};
	private static final Map<UUID, Sitting> SITTINGS = new HashMap<>();

	private static final class Sitting {
		final Vec3 center;
		final ServerLevel level;
		final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.literal("The Long Wick"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
		final List<RivalShinobi> rivals = new ArrayList<>();
		float flame = 100;
		int ticks;
		int duel;
		int rest;

		Sitting(ServerLevel level, Vec3 center) {
			this.level = level;
			this.center = center;
		}
	}

	private Exam() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> close(handler.player));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SITTINGS.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Exam::tick));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && sitting(player)) {
				player.setHealth(player.getMaxHealth() / 2);
				fail(player, "Odalys steps in before the last blow lands.");
				return false;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			Sitting sitting = SITTINGS.get(entity.getUUID());
			if (sitting != null && sitting.duel == 0 && taken > 0) {
				sitting.flame -= 9;
			}
		});
	}

	public static boolean sitting(ServerPlayer player) {
		return SITTINGS.containsKey(player.getUUID());
	}

	/** 0 during the Long Wick, then the number of the duel; -1 if there is no exam. */
	public static int duel(ServerPlayer player) {
		return sitting(player) ? SITTINGS.get(player.getUUID()).duel : -1;
	}

	public static boolean begin(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (!data.rank().atLeast(Rank.LANTERN)) {
			say(player, "Odalys does not look up. \"Lanterns and above.\"", ChatFormatting.GRAY);
			return false;
		}
		if (data.rank() == Rank.ECLIPSE) {
			say(player, "\"There is nothing above you but the crack in the moon.\"", ChatFormatting.GRAY);
			return false;
		}
		if (sitting(player) || !JutsuCaster.ready(player, "exam") || player.level().getDifficulty() == Difficulty.PEACEFUL) {
			say(player, "\"Not now. Come back when you have your breath.\"", ChatFormatting.GRAY);
			return false;
		}
		BlockPos village = WorldSetup.village(player.level());
		boolean near = village != null && player.level() == player.level().getServer().overworld() && Town.of(player.level()).holds(village, player.blockPosition(), 50);
		Vec3 center = near ? Vec3.atBottomCenterOf(village.offset(Town.of(player.level()).arena)) : player.position();
		Vessel.fold(player);
		Squad.dismiss(player);
		player.connection.teleport(center.x, center.y, center.z, player.getYRot(), 0);
		player.setHealth(player.getMaxHealth());
		data.withChakra(data.maxChakra()).save(player);
		Sitting sitting = new Sitting(player.level(), center);
		sitting.bar.addPlayer(player);
		SITTINGS.put(player.getUUID(), sitting);
		Payloads.send(player, new Payloads.Intro("The Long Wick", "Keep the lantern lit for one minute", 0xFFFFC46B));
		return true;
	}

	private static void tick(ServerPlayer player) {
		Sitting sitting = SITTINGS.get(player.getUUID());
		if (sitting == null) {
			return;
		}
		if (player.level() != sitting.level || player.position().distanceTo(sitting.center) > ARENA) {
			fail(player, "You left the grounds.");
			return;
		}
		sitting.ticks++;
		if (sitting.duel == 0) {
			wick(player, sitting);
		} else {
			duels(player, sitting);
		}
	}

	private static void wick(ServerPlayer player, Sitting sitting) {
		if (sitting.flame <= 0) {
			fail(player, "The lantern gutters and goes out.");
			return;
		}
		int left = Math.max(0, WICK_TICKS - sitting.ticks);
		sitting.bar.setName(Component.literal("The Long Wick: " + (left + 19) / 20 + "s"));
		sitting.bar.setProgress(Math.clamp(sitting.flame / 100, 0, 1));
		if (sitting.ticks % 10 == 0) {
			Payloads.broadcast(sitting.level, "wick", player.position(), new Vec3(sitting.flame / 100, 0, 0));
		}
		int together = 2 + ShinobiData.of(player).rank().ordinal();
		sitting.rivals.removeIf(RivalShinobi::isRemoved);
		if (sitting.ticks > 80 && sitting.ticks % 90 == 0 && sitting.rivals.size() < together) {
			enter(player, sitting, null, 14 + 6 * ShinobiData.of(player).rank().ordinal());
		}
		if (left == 0) {
			clear(sitting);
			sitting.duel = 1;
			sitting.rest = REST + 40;
			player.setHealth(player.getMaxHealth());
			Payloads.send(player, new Payloads.Intro("Three Duels", "One at a time. No teammates.", 0xFFFFC46B));
		}
	}

	private static void duels(ServerPlayer player, Sitting sitting) {
		sitting.rivals.removeIf(RivalShinobi::isRemoved);
		if (!sitting.rivals.isEmpty()) {
			RivalShinobi rival = sitting.rivals.getFirst();
			sitting.bar.setName(Component.literal("Duel " + sitting.duel + ": " + rival.getName().getString() + ", " + rival.style().title));
			sitting.bar.setProgress(Math.clamp(rival.getHealth() / rival.getMaxHealth(), 0, 1));
			return;
		}
		if (sitting.rest-- > 0) {
			return;
		}
		int first = Math.floorMod(player.getUUID().hashCode() + ShinobiData.of(player).rank().ordinal(), Style.values().length);
		int pick = (first + sitting.duel) % Style.values().length;
		RivalShinobi rival = enter(player, sitting, CANDIDATES[pick], 50 + 35 * ShinobiData.of(player).rank().ordinal());
		if (rival != null) {
			rival.school(Style.values()[pick]);
			sitting.rest = REST;
		}
	}

	private static RivalShinobi enter(ServerPlayer player, Sitting sitting, String name, float health) {
		RivalShinobi rival = ModEntities.RIVAL.create(sitting.level, EntitySpawnReason.EVENT);
		if (rival == null) {
			return null;
		}
		rival.snapTo(player.getX(), player.getY(), player.getZ(), 0, 0);
		Vec3 at = Stride.footing(rival, player.position(), 7, 12);
		if (at == null) {
			return null;
		}
		rival.school(Style.values()[sitting.level.getRandom().nextInt(Style.values().length)]).sit(player, name, health);
		rival.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
		sitting.level.addFreshEntity(rival);
		Payloads.broadcast(sitting.level, "swap", at, Vec3.ZERO);
		sitting.rivals.add(rival);
		return rival;
	}

	/** An opponent has given in. */
	public static void yielded(UUID examinee, RivalShinobi rival) {
		Sitting sitting = SITTINGS.get(examinee);
		if (sitting == null || !sitting.rivals.remove(rival) || !(sitting.level.getPlayerByUUID(examinee) instanceof ServerPlayer player)) {
			return;
		}
		if (sitting.duel == 0) {
			sitting.flame = Math.min(100, sitting.flame + 6);
			return;
		}
		say(player, rival.getName().getString() + " yields.", ChatFormatting.AQUA);
		player.heal(10);
		if (++sitting.duel > 3) {
			pass(player);
		}
	}

	private static void pass(ServerPlayer player) {
		close(player);
		ShinobiData data = ShinobiData.of(player);
		Rank next = Rank.values()[Math.min(Rank.values().length - 1, data.rank().ordinal() + 1)];
		boolean first = data.masteryOf("exams") == 0;
		data.practised("exams").save(player);
		dev.hollowmoon.tutorial.Lesson.EXAM.done(player);
		Payloads.send(player, new Payloads.Intro(next.title, "Odalys lowers her lantern to you", 0xFFFFD27A));
		Payloads.broadcast(player.level(), "contract", player.position(), Vec3.ZERO);
		Progression.award(player, Math.max(50, next.xpNeeded - data.xp()));
		if (first) {
			player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.SEALING_TAG), Prediction.SERVER_ONLY);
			say(player, "She presses a folded tag into your hand. \"There is an owl looking for somewhere to live.\"", ChatFormatting.GOLD);
		}
	}

	private static void fail(ServerPlayer player, String why) {
		close(player);
		JutsuCaster.cool(player, "exam", 1200);
		say(player, why + " You have failed, for today.", ChatFormatting.RED);
	}

	private static void clear(Sitting sitting) {
		sitting.rivals.forEach(RivalShinobi::discard);
		sitting.rivals.clear();
	}

	private static void close(ServerPlayer player) {
		Sitting sitting = SITTINGS.remove(player.getUUID());
		if (sitting != null) {
			sitting.bar.removeAllPlayers();
			clear(sitting);
		}
	}

	private static void say(ServerPlayer player, String text, ChatFormatting color) {
		player.sendSystemMessage(Component.literal(text).withStyle(color));
	}
}
