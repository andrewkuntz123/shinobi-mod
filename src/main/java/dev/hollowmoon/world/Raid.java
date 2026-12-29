package dev.hollowmoon.world;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Style;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Three waves from a rival village, marching for the ward lamp in the south plaza. If it goes dark, they have won. */
public final class Raid {
	public static final int WAVES = 3;
	private static final int REST = 160;
	private static final int LONGEST = 7200;
	private static final double REACH = 7;
	private static Raid current;
	private final ServerLevel level;
	private final Style.Village from;
	private final Vec3 gate;
	private final BlockPos ward;
	private final ServerBossEvent bar;
	private final List<RivalShinobi> raiders = new ArrayList<>();
	private float light = 100;
	private int wave;
	private int rest = 100;
	private int age;

	private Raid(ServerLevel level, Style.Village from, BlockPos ward, Vec3 gate) {
		this.level = level;
		this.from = from;
		this.ward = ward;
		this.gate = gate;
		bar = new ServerBossEvent(UUID.randomUUID(), Component.literal("Raid"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> current = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (current != null) {
				current.tick();
			}
		});
	}

	public static boolean running() {
		return current != null;
	}

	public static int wave() {
		return current == null ? 0 : current.wave;
	}

	public static float light() {
		return current == null ? 0 : current.light;
	}

	/** Raids the village. */
	public static boolean start(ServerLevel level) {
		BlockPos village = WorldSetup.village(level);
		return village != null && start(level, village.offset(0, Tsukikage.terrace(26) + 1, 26), Vec3.atCenterOf(village.offset(0, 9, Tsukikage.RADIUS + 8)));
	}

	static boolean start(ServerLevel level, BlockPos ward, Vec3 gate) {
		if (current != null || level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		Style.Village from = Style.Village.values()[level.getRandom().nextInt(Style.Village.values().length)];
		current = new Raid(level, from, ward, gate);
		for (ServerPlayer player : current.defenders()) {
			Payloads.send(player, new Payloads.Intro(from.title + " is at the gate", "Raiders from " + from.epithet + ". Keep the ward lamp lit.", from.styles.getFirst().color));
		}
		return true;
	}

	private List<ServerPlayer> defenders() {
		return level.players().stream().filter(player -> player.blockPosition().closerThan(ward, 110) && !player.isSpectator()).toList();
	}

	private void tick() {
		List<ServerPlayer> defenders = defenders();
		if (++age % 20 == 0) {
			List.copyOf(bar.getPlayers()).stream().filter(player -> !defenders.contains(player)).forEach(bar::removePlayer);
			defenders.forEach(bar::addPlayer);
			Payloads.broadcast(level, "ward", Vec3.atBottomCenterOf(ward), new Vec3(light / 100, 0, 0));
			for (RivalShinobi raider : raiders) {
				if (raider.isAlive() && raider.blockPosition().closerThan(ward, REACH)) {
					light -= 1;
				}
			}
		}
		raiders.removeIf(raider -> raider.isRemoved() || !raider.isAlive());
		bar.setName(Component.literal("Ward lamp, wave " + Math.max(1, wave) + " of " + WAVES + ", " + raiders.size() + " raiders"));
		bar.setProgress(Math.clamp(light / 100, 0, 1));
		if (light <= 0 || age > LONGEST || defenders.isEmpty() && age % 200 == 0) {
			end(defenders, false);
		} else if (raiders.isEmpty() && --rest <= 0) {
			if (wave == WAVES) {
				end(defenders, true);
			} else {
				send(defenders);
			}
		}
	}

	private void send(List<ServerPlayer> defenders) {
		wave++;
		rest = REST;
		int strength = defenders.stream().mapToInt(player -> ShinobiData.of(player).rank().ordinal()).max().orElse(1);
		int count = 2 + wave + strength / 2 + Math.max(0, defenders.size() - 1);
		for (int i = 0; i < count; i++) {
			RivalShinobi raider = Hunt.place(level, ModEntities.RIVAL, gate.x + (i % 5 - 2) * 2, gate.z + i / 5 * 2);
			if (raider != null) {
				raider.school(from.styles.get(i % from.styles.size())).march(ward);
				raiders.add(raider);
			}
		}
	}

	private void end(List<ServerPlayer> defenders, boolean held) {
		current = null;
		bar.removeAllPlayers();
		raiders.forEach(RivalShinobi::discard);
		if (held && !defenders.isEmpty()) {
			Rebuild.advance(defenders.getFirst(), Chapter.Kind.DEFEND, 1);
		}
		for (ServerPlayer player : defenders) {
			if (held) {
				Payloads.send(player, new Payloads.Intro("The lamp still burns", from.title + " goes home hungry", 0xFFFFD27A));
				dev.hollowmoon.tutorial.Lesson.RAID.done(player);
				Progression.award(player, 220);
				player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.MOONSTEEL), Prediction.SERVER_ONLY);
			} else {
				player.sendSystemMessage(Component.literal("The ward lamp goes dark. " + from.title + " takes what it came for and leaves.").withStyle(ChatFormatting.RED));
			}
		}
	}

	/** Ends a raid with no result. */
	public static void stop() {
		if (current != null) {
			current.bar.removeAllPlayers();
			current.raiders.forEach(RivalShinobi::discard);
			current = null;
		}
	}
}
