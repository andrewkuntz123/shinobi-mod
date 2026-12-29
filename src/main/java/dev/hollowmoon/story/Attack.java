package dev.hollowmoon.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.Hollowmaw.Act;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Raid;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.Ruin;
import dev.hollowmoon.world.WorldSetup;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The night Hollowmaw came through the moon. The first time, it is real: the village in the world falls as it is struck.
 * Played again later, it is only a memory, and nothing is broken. Both sides keep the same clock, see {@link Script}.
 */
public final class Attack {
	private static final int PATIENCE = 400;
	private static Attack current;
	private static int soon;

	/** Where a watcher belongs. Saved with the player, so a crash in the middle of the scene cannot leave them a ghost. */
	public record Seat(double x, double y, double z, float yaw, float pitch, int mode) {
		static final Codec<Seat> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.DOUBLE.fieldOf("x").forGetter(Seat::x), Codec.DOUBLE.fieldOf("y").forGetter(Seat::y), Codec.DOUBLE.fieldOf("z").forGetter(Seat::z),
			Codec.FLOAT.fieldOf("yaw").forGetter(Seat::yaw), Codec.FLOAT.fieldOf("pitch").forGetter(Seat::pitch), Codec.INT.fieldOf("mode").forGetter(Seat::mode)
		).apply(i, Seat::new));
		static final AttachmentType<Seat> TYPE = AttachmentRegistry.create(HollowMoon.id("seat"), b -> b.persistent(CODEC));
	}

	private final ServerLevel level;
	private final BlockPos village;
	private final Vec3 center;
	private final boolean real;
	private final long clockBefore;
	private final Map<UUID, ServerPlayer> watching = new HashMap<>();
	private final Set<UUID> ready = new HashSet<>();
	private Hollowmaw beast;
	private int waited;
	private int tick = -1;

	private Attack(ServerLevel level, BlockPos village, boolean real) {
		this.level = level;
		this.village = village;
		this.center = Vec3.atBottomCenterOf(village);
		this.real = real;
		this.clockBefore = clock(level) == null ? 0 : level.getServer().clockManager().getInstance(clock(level)).totalTicks();
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (current != null) {
				current.finish();
			}
			soon = 0;
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> release(handler.player, null));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (current != null) {
				current.watching.remove(handler.player.getUUID());
			}
			release(handler.player, null);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.overworld();
			if (current != null) {
				current.tick();
			} else if (WorldSetup.stage(level) == Chapter.BEFORE && BuildQueue.isIdle() && WorldSetup.village(level) != null
				&& level.players().stream().anyMatch(player -> player.isAlive() && player.tickCount > 60) && ++soon > 20) {
				soon = 0;
				start(level, true);
			}
		});
	}

	public static boolean running() {
		return current != null;
	}

	/** The tick the scene is on, or -1. */
	public static int tickNow() {
		return current == null ? -1 : current.tick;
	}

	public static boolean start(ServerLevel level, boolean real) {
		BlockPos village = WorldSetup.village(level);
		if (current != null || village == null || !BuildQueue.isIdle() || Raid.running()) {
			return false;
		}
		Attack attack = new Attack(level, village, real || WorldSetup.stage(level) == Chapter.BEFORE);
		for (ServerPlayer player : List.copyOf(level.players())) {
			if (player.isAlive() && !Exam.sitting(player)) {
				attack.seat(player);
			}
		}
		if (attack.watching.isEmpty()) {
			return false;
		}
		current = attack;
		return true;
	}

	private void seat(ServerPlayer player) {
		// Anyone without the mod's screens could not see the scene, so they are left alone.
		if (!ServerPlayNetworking.canSend(player, Payloads.Scene.TYPE)) {
			return;
		}
		Vessel.fold(player);
		Squad.dismiss(player);
		player.stopRiding();
		player.setAttached(Seat.TYPE, new Seat(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer().getId()));
		player.setGameMode(GameType.SPECTATOR);
		player.connection.teleport(center.x, center.y + 46, center.z + 6, 180, 20);
		watching.put(player.getUUID(), player);
		Payloads.send(player, new Payloads.Scene(-2, center));
	}

	/** Puts a watcher back as they were, or at a given spot. */
	private static void release(ServerPlayer player, Vec3 to) {
		Seat seat = player.getAttached(Seat.TYPE);
		if (seat == null) {
			return;
		}
		player.removeAttached(Seat.TYPE);
		player.setGameMode(GameType.byId(seat.mode));
		player.resetFallDistance();
		if (to == null) {
			player.connection.teleport(seat.x, seat.y, seat.z, seat.yaw, seat.pitch);
		} else {
			player.connection.teleport(to.x, to.y, to.z, 180, 0);
		}
	}

	/** The client says it has loaded the village, or that the player wants to skip. */
	public static void hear(ServerPlayer player, String word) {
		if (current == null || !current.watching.containsKey(player.getUUID())) {
			return;
		}
		if (word.equals("ready")) {
			current.ready.add(player.getUUID());
		} else if (word.equals("skip")) {
			current.watching.remove(player.getUUID());
			current.leave(player);
			if (current.watching.isEmpty()) {
				current.finish();
			}
		}
	}

	private void tick() {
		if (watching.isEmpty()) {
			finish();
			return;
		}
		if (tick < 0) {
			if (!ready.containsAll(watching.keySet()) && ++waited < PATIENCE) {
				return;
			}
			setClock(13350);
			beast = ModEntities.HOLLOWMAW.create(level, EntitySpawnReason.TRIGGERED);
		}
		tick++;
		if (tick % 20 == 0) {
			watching.values().forEach(player -> Payloads.send(player, new Payloads.Scene(tick, center)));
		}
		Script.Pose pose = Script.pose(tick);
		if (beast != null && tick >= Script.OPENS && tick < Script.SEALED) {
			beast.act(pose.act());
			Vec3 at = center.add(pose.at());
			if (level.getEntity(beast.getUUID()) == null) {
				beast.snapTo(at.x, at.y, at.z, pose.yaw(), 0);
				level.addFreshEntity(beast);
			}
			beast.setPos(at);
			beast.setYRot(pose.yaw());
			beast.setYBodyRot(pose.yaw());
			beast.setYHeadRot(pose.yaw());
			if (pose.act() == Act.RUN && tick % 8 == 0) {
				Payloads.broadcast(level, "maw_step", at, Vec3.ZERO);
				dust(at, 12, 5);
			}
		}
		beats(pose);
		if (tick >= Script.END) {
			finish();
		}
	}

	private void beats(Script.Pose pose) {
		Vec3 at = center.add(pose.at());
		switch (tick) {
			case Script.OPENS -> show("rift", center.add(Script.RIFT), Vec3.ZERO);
			case Script.LANDS -> {
				show("maw_land", at, Vec3.ZERO);
				hit(Ruin.District.GATE, at);
			}
			case Script.ROARS -> show("maw_roar", at.add(0, 16, 0), pose.facing());
			case Script.CLAWS -> {
				show("maw_claws", at.add(pose.facing().scale(14)).add(0, 6, 0), pose.facing());
				hit(Ruin.District.WEST, at);
			}
			case Script.SWEEPS -> {
				show("maw_sweep", at.add(0, 3, 0), pose.facing());
				hit(Ruin.District.PLAZA, at);
			}
			case Script.LEAPT -> {
				show("maw_land", at, Vec3.ZERO);
				hit(Ruin.District.EAST, at);
			}
			case Script.BREATHES -> show("maw_charge", at.add(pose.facing().scale(15)).add(0, 13, 0), pose.facing());
			case Script.FIRES -> show("maw_beam", at.add(pose.facing().scale(15)).add(0, 13, 0), center.add(Script.SPIRE));
			case Script.FIRES + 12 -> {
				show("maw_blast", center.add(Script.SPIRE), Vec3.ZERO);
				hit(Ruin.District.SPIRE, center.add(Script.SPIRE).add(0, 0, 14));
			}
			case Script.BINDS -> show("maw_bind", center.add(0, 27, 0), center.add(Script.pose(Script.BINDS).at()).add(0, 10, 0));
			case Script.SEALED -> {
				show("maw_sealed", center.add(0, 27, 0), Vec3.ZERO);
				if (beast != null) {
					beast.discard();
				}
				hit(Ruin.District.SHARD, center.add(0, 27, 0));
			}
			case Script.DAWN -> {
				setClock(23600);
				if (real) {
					WorldSetup.afterTheFall(level);
				}
			}
			default -> {
			}
		}
	}

	private void show(String effect, Vec3 at, Vec3 aim) {
		Payloads.broadcast(level, effect, at, aim);
	}

	private void hit(Ruin.District district, Vec3 from) {
		dust(from, 60, 14);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, from.x, from.y + 3, from.z, 6, 9, 3, 9, 0);
		if (real) {
			Ruin.strike(level, village, district, from);
		}
	}

	private void dust(Vec3 at, int count, double spread) {
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y + 1, at.z, count, spread, 1.5, spread, 0.04);
	}

	private void leave(ServerPlayer player) {
		// The first time, everyone comes to at the gate, the morning after.
		release(player, real ? center.add(0, 9, 61) : null);
		Payloads.send(player, new Payloads.Scene(-1, center));
		if (real) {
			WorldSetup.welcome(player);
		}
	}

	/** Ends the scene whatever point it has reached, and leaves the world as the story says it should be. */
	private void finish() {
		current = null;
		if (beast != null) {
			beast.discard();
		}
		if (real && WorldSetup.stage(level) == Chapter.BEFORE) {
			for (Ruin.District district : Ruin.District.values()) {
				Ruin.strike(level, village, district, null);
			}
			BuildQueue.add(() -> WorldSetup.afterTheFall(level));
		}
		setClock(real ? 24000 : clockBefore + Math.max(0, tick));
		watching.values().forEach(this::leave);
		Rebuild.tellAll(level);
	}

	private static Holder<WorldClock> clock(ServerLevel level) {
		return level.dimensionType().defaultClock().orElse(null);
	}

	private void setClock(long time) {
		Holder<WorldClock> clock = clock(level);
		if (clock != null) {
			level.getServer().clockManager().setTotalTicks(clock, time);
		}
	}
}
