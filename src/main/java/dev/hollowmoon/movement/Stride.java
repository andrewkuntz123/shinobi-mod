package dev.hollowmoon.movement;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Chakra in the soles of the feet: standing on water, running on walls and leaping between trees. The player's own game
 * moves the body, as Minecraft always does; the server checks that there is a wall or a branch and takes the chakra.
 */
public final class Stride {
	public static final int NONE = 0;
	public static final int CLIMB = 1;
	public static final int RUN = 2;
	public static final int LEAP = 3;
	/** Just above the waterline, so walking on it does not count as being in the water. */
	public static final VoxelShape SURFACE = Block.column(16, 0, 14.25);
	public static final float WALL_COST = 0.4F;
	public static final float LEAP_COST = 4;
	public static final float LEAST = 4;
	private static final float WATER_COST = 0.5F;
	private static final int SOFT_LANDING = 80;
	private static final Map<UUID, Integer> WALLS = new HashMap<>();
	private static final Map<UUID, Long> LEAPT = new HashMap<>();

	private Stride() {
	}

	public static void init() {
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Step.TYPE, (payload, context) -> step(context.player(), payload.mode()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			WALLS.remove(handler.player.getUUID());
			LEAPT.remove(handler.player.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Stride::hold));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player)
			|| !source.is(DamageTypeTags.IS_FALL) || now(player) - LEAPT.getOrDefault(player.getUUID(), -1000L) > SOFT_LANDING);
	}

	/** Whether water should hold this player up. Sneaking lets them sink. */
	public static boolean treads(Player player) {
		return !player.isShiftKeyDown() && !player.isSpectator() && !player.isPassenger() && !player.isSwimming()
			&& player.fallDistance < 4 && ShinobiData.of(player).chakra() >= LEAST;
	}

	public static boolean onWater(Player player) {
		return player.onGround() && !player.isInWater() && player.level().getFluidState(player.blockPosition()).is(FluidTags.WATER);
	}

	/** Called on the ordinary chakra beat. True if chakra went out instead of coming in. */
	public static boolean pays(ServerPlayer player) {
		if (WALLS.containsKey(player.getUUID())) {
			return true;
		}
		if (!onWater(player)) {
			return false;
		}
		ShinobiData data = ShinobiData.of(player);
		data.withChakra(data.chakra() - WATER_COST).save(player);
		dev.hollowmoon.tutorial.Lesson.WATER.done(player);
		return true;
	}

	/** Bark or leaves underfoot. */
	public static boolean onBranch(Level level, BlockPos feet) {
		for (int down = 0; down <= 2; down++) {
			BlockState state = level.getBlockState(feet.below(down));
			if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
				return true;
			}
		}
		return false;
	}

	public static boolean touchesWall(Player player) {
		return !player.level().noCollision(player, player.getBoundingBox().inflate(0.35, -0.1, 0.35));
	}

	public static void step(ServerPlayer player, int mode) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		if (mode == LEAP) {
			ShinobiData data = ShinobiData.of(player);
			if (data.chakra() >= LEAP_COST && onBranch(player.level(), player.blockPosition())) {
				data.withChakra(data.chakra() - LEAP_COST).save(player);
				LEAPT.put(player.getUUID(), now(player));
				player.resetFallDistance();
				dev.hollowmoon.tutorial.Lesson.LEAP.done(player);
				Payloads.broadcast(player.level(), "leap", player.position(), player.getLookAngle());
			}
			return;
		}
		if (mode == NONE || !touchesWall(player)) {
			let(player);
		} else if (!Integer.valueOf(mode).equals(WALLS.put(player.getUUID(), mode))) {
			Payloads.toWatchers(player, new Payloads.Striding(player.getId(), mode));
			(mode == RUN ? dev.hollowmoon.tutorial.Lesson.WALL : dev.hollowmoon.tutorial.Lesson.CLIMB).done(player);
		}
	}

	private static void let(ServerPlayer player) {
		if (WALLS.remove(player.getUUID()) != null) {
			Payloads.toWatchers(player, new Payloads.Striding(player.getId(), NONE));
		}
	}

	private static void hold(ServerPlayer player) {
		if (!WALLS.containsKey(player.getUUID())) {
			return;
		}
		ShinobiData data = ShinobiData.of(player);
		if (!player.isAlive() || player.onGround() || data.chakra() < WALL_COST || !touchesWall(player)) {
			let(player);
			return;
		}
		data.withChakra(data.chakra() - WALL_COST).save(player);
		player.resetFallDistance();
	}

	public static boolean onWall(ServerPlayer player) {
		return WALLS.containsKey(player.getUUID());
	}

	private static long now(ServerPlayer player) {
		return player.level().getServer().getTickCount();
	}

	/** Free footing on a ring around a point, or null. Used by everyone who vanishes and reappears. */
	public static Vec3 footing(net.minecraft.world.entity.LivingEntity who, Vec3 around, double from, double to) {
		double turn = who.getRandom().nextDouble() * Math.TAU;
		for (double r = from; r <= to; r += 1) {
			for (int i = 0; i < 12; i++) {
				double a = turn + i * Math.TAU / 12;
				for (int dy = 1; dy >= -2; dy--) {
					Vec3 at = new Vec3(around.x + Math.cos(a) * r, Math.floor(around.y + 0.01) + dy, around.z + Math.sin(a) * r);
					BlockPos below = BlockPos.containing(at).below();
					if (who.level().noCollision(who, who.getBoundingBox().move(at.subtract(who.position())))
						&& !who.level().getBlockState(below).getCollisionShape(who.level(), below).isEmpty()) {
						return at;
					}
				}
			}
		}
		return null;
	}
}
