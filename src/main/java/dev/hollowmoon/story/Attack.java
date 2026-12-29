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
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.Raid;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.Ruin;
import dev.hollowmoon.world.Tsukikage;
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
import net.minecraft.util.Mth;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The night Hollowmaw came through the moon. The first time, it is real: the village in the world falls as it is struck.
 * Played again later, it is only a memory, and nothing is broken. Both sides keep the same clock, see {@link Script}.
 */
public final class Attack {
	/** Said after the name of an effect that is drawn as large as the beast. */
	private static final String BIG = "@" + (int) Script.GIANT;
	private static final int PATIENCE = 600;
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
	/** The scene is asked for as soon as someone is there, but the village may still be rising. Until it stands, the screen shows how far it is. */
	private boolean opened;
	private boolean hasty;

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
			} else if (WorldSetup.stage(level) == Chapter.BEFORE && WorldSetup.village(level) != null && WorldSetup.large(level)
				&& level.players().stream().anyMatch(player -> player.isAlive() && player.tickCount > 20) && ++soon > 5) {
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

	public static boolean start(ServerLevel level, boolean first) {
		BlockPos village = WorldSetup.village(level);
		boolean real = first || WorldSetup.stage(level) == Chapter.BEFORE;
		if (current != null || village == null || !WorldSetup.large(level) || !real && !BuildQueue.isIdle() || Raid.running()) {
			return false;
		}
		Attack attack = new Attack(level, village, real);
		for (ServerPlayer player : List.copyOf(level.players())) {
			if (player.isAlive() && !Exam.sitting(player)) {
				attack.seat(player);
			}
		}
		if (attack.watching.isEmpty()) {
			return false;
		}
		current = attack;
		BuildQueue.hurry(true);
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
		watching.put(player.getUUID(), player);
		Payloads.send(player, new Payloads.Scene(progress(), center));
	}

	/** What a waiting screen shows, in one number: -100 is nothing built, -200 is everything. */
	private static int progress() {
		return -100 - (int) (100 * BuildQueue.progress());
	}

	/** Everyone is moved to where the village will be drawn around them. */
	private void open() {
		opened = true;
		BuildQueue.hurry(false);
		watching.values().forEach(player -> {
			follow(player, 0);
			Payloads.send(player, new Payloads.Scene(-2, center));
		});
		if (hasty) {
			finish();
		}
	}

	/** Watchers who see far enough hang over the lake. For the others the land is loaded around the camera, so they are carried along. */
	private void follow(ServerPlayer player, int when) {
		double sees = 16 * Math.min(player.requestedViewDistance(), level.getServer().getPlayerList().getViewDistance());
		double lean = Math.clamp(1.1 - sees / 210, 0.0, 0.7);
		Vec3 camera = Script.camera(when).at();
		player.connection.teleport(center.x + camera.x * lean, center.y + 100, center.z + camera.z * lean, 180, 20);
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
		} else if (word.equals("skip") && !current.opened) {
			// There is nowhere to wake up yet.
			current.hasty = true;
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
		if (!opened) {
			if (BuildQueue.isIdle()) {
				open();
			} else if (++waited % 10 == 0) {
				watching.values().forEach(player -> Payloads.send(player, new Payloads.Scene(progress(), center)));
			}
			return;
		}
		if (tick < 0) {
			if (!ready.containsAll(watching.keySet()) && ++waited < PATIENCE) {
				return;
			}
			setClock(13350);
			Tsukikage.hold(level, village);
			beast = ModEntities.HOLLOWMAW.create(level, EntitySpawnReason.TRIGGERED);
		}
		tick++;
		if (tick % 20 == 0) {
			watching.values().forEach(player -> follow(player, tick + 30));
			watching.values().forEach(player -> Payloads.send(player, new Payloads.Scene(tick, center)));
		}
		Script.Pose pose = Script.pose(tick);
		if (beast != null && tick >= Script.OPENS && tick < Script.SEALED) {
			beast.act(pose.act());
			Vec3 at = near(center.add(pose.at()));
			if (level.getEntity(beast.getUUID()) == null) {
				beast.snapTo(at.x, at.y, at.z, pose.yaw(), 0);
				level.addFreshEntity(beast);
			}
			beast.setPos(at);
			beast.setYRot(pose.yaw());
			beast.setYBodyRot(pose.yaw());
			beast.setYHeadRot(pose.yaw());
			Vec3 feet = center.add(pose.at());
			if (pose.act() == Act.RUN && feet.y < center.y + 14 && tick % 7 == 0) {
				show("maw_step" + BIG, feet, Vec3.ZERO);
				dust(feet, 20, 9);
			}
		}
		beats(pose);
		if (tick >= Script.END) {
			finish();
		}
	}

	/** Watchers draw the beast where the timetable says. It only has to exist close enough to them to be sent at all. */
	private Vec3 near(Vec3 at) {
		Vec3 seat = watching.values().iterator().next().position();
		double away = Math.hypot(at.x - seat.x, at.z - seat.z);
		return away <= 100 ? at : new Vec3(Mth.lerp(100 / away, seat.x, at.x), at.y, Mth.lerp(100 / away, seat.z, at.z));
	}

	private void beats(Script.Pose pose) {
		Vec3 at = center.add(pose.at());
		Vec3 spire = center.add(Script.SPIRE);
		Vec3 shard = center.add(Script.SHARD);
		Vec3 mouth = center.add(Script.mouth(tick));
		switch (tick) {
			case Script.OPENS -> show("rift" + BIG, center.add(Script.RIFT), Vec3.ZERO);
			case Script.LANDS -> {
				show("maw_land" + BIG, at, Vec3.ZERO);
				hit(Ruin.District.GATE, at);
			}
			case Script.ROARS -> show("maw_roar" + BIG, at.add(0, 16 * Script.GIANT, 0), pose.facing());
			case Script.SWEEPS -> {
				show("maw_sweep" + BIG, at.add(0, 4, 0), pose.facing());
				dust(at, 60, 26);
			}
			case Script.CLAWS -> {
				show("maw_claws" + BIG, at.add(pose.facing().scale(26)).add(0, 11, 0), pose.facing());
				hit(Ruin.District.PLAZA, at);
			}
			case Script.WEST -> {
				show("maw_land" + BIG, at, Vec3.ZERO);
				hit(Ruin.District.WEST, at);
			}
			case Script.WEST + 14 -> show("maw_claws" + BIG, at.add(pose.facing().scale(26)).add(0, 11, 0), pose.facing());
			case Script.EAST -> {
				show("maw_land" + BIG, at, Vec3.ZERO);
				hit(Ruin.District.EAST, at);
			}
			case Script.BREATHES -> show("maw_charge" + BIG, mouth, pose.facing());
			case Script.FIRES -> show("maw_burn", mouth, spire);
			case Script.CUTS -> {
				show("maw_blast" + BIG, spire, Vec3.ZERO);
				hit(Ruin.District.SPIRE, spire.add(0, 0, 24));
			}
			case Script.REACHES -> show("maw_roar" + BIG, at.add(0, 16 * Script.GIANT, 0), pose.facing());
			case Script.BINDS -> show("maw_bind", shard, at.add(0, 20, 0));
			case Script.SEALED -> {
				show("maw_sealed" + BIG, shard, Vec3.ZERO);
				if (beast != null) {
					beast.discard();
				}
				hit(Ruin.District.SHARD, shard);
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
		volley(at);
		// The breath sets fire to what it crosses.
		if (tick > Script.FIRES && tick < Script.CUTS && tick % 5 == 0) {
			Vec3 burning = center.add(Script.BURNS_FROM.lerp(Script.SPIRE, (tick - Script.FIRES) / (double) (Script.CUTS - Script.FIRES)));
			Vec3 roof = new Vec3(burning.x, center.y + 14, burning.z);
			dust(roof, 24, 8);
			show("maw_shatter" + BIG, roof, Vec3.ZERO);
		}
		// Pieces of the shard come down all over the village.
		if (tick > Script.SEALED + 4 && tick < Script.SEALED + 44 && tick % 4 == 0) {
			double a = tick * 2.4;
			double r = 40 + tick * 37 % 100;
			int dx = (int) (Math.cos(a) * r);
			int dz = (int) (Math.sin(a) * r);
			show("maw_splinter" + BIG, center.add(dx, Plan.surface(dx, dz) + 1, dz), Vec3.ZERO);
		}
	}

	/** Everything the village has, thrown from the roofs at the thing in the gate. */
	private void volley(Vec3 at) {
		int since = tick - Script.VOLLEY;
		Vec3 chest = at.add(0, 24, -14);
		if (since >= 0 && since <= 44 && since % 4 == 0) {
			int side = since % 8 == 0 ? 1 : -1;
			Vec3 roof = center.add(side * (26 + since * 7 % 30), 24, 84 + since * 5 % 34);
			show(since % 12 == 0 ? "crescent_gale" : "thornbolt", roof, since % 12 == 0 ? chest.subtract(roof).normalize() : chest);
		}
		switch (since) {
			case 6 -> show("cinder_bloom@3", chest, Vec3.ZERO);
			case 12 -> show("stitched_sky@1.6", at.add(-8, 0, -10), Vec3.ZERO);
			case 2 -> show("moonfall@2.2", at.add(4, 2, -12), Vec3.ZERO);
			default -> {
			}
		}
	}

	private void show(String effect, Vec3 at, Vec3 aim) {
		Payloads.broadcast(level, effect, at, aim, level.getRandom().nextLong(), 420);
	}

	private void hit(Ruin.District district, Vec3 from) {
		dust(from, 120, 26);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, from.x, from.y + 5, from.z, 14, 18, 6, 18, 0);
		if (real) {
			Ruin.strike(level, village, district, from);
		}
	}

	private void dust(Vec3 at, int count, double spread) {
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y + 1, at.z, count, spread, 1.5, spread, 0.04);
	}

	private void leave(ServerPlayer player) {
		// The first time, everyone comes to at the gate, the morning after.
		release(player, real ? center.add(0, 2 * 6 + 1, Plan.RADIUS - 20) : null);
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
		BuildQueue.hurry(false);
		if (real && !opened) {
			// Everyone left before there was anything to see. It is still to come, for whoever returns first.
			watching.values().forEach(player -> release(player, null));
			return;
		}
		if (real && WorldSetup.stage(level) == Chapter.BEFORE) {
			WorldSetup.ruinNow(level, village);
		}
		if (tick >= 0) {
			BuildQueue.add(() -> Tsukikage.release(level, village));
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
