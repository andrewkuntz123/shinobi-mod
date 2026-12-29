package dev.hollowmoon.seal;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.SwapLog;
import dev.hollowmoon.jutsu.CastContext;
import dev.hollowmoon.jutsu.HandSigns;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.network.Payloads;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Nagihane, the owl under the moon, sealed inside a player. Wounds crack the seal. First a mantle of feathers leaks out,
 * then the whole owl can be let loose. It must be held: when the grip runs out, the owl flies on its own for a while.
 */
public final class Vessel {
	/** Kept with technique mastery under this name. */
	public static final String KEY = "vessel";
	public static final int CLOAKED = 1;
	public static final int LOOSED = 2;
	public static final float CLOAK_AT = 40;
	private static final float CLOAK_FADES = 20;
	private static final net.minecraft.resources.Identifier ROOM = dev.hollowmoon.HollowMoon.id("owl_camera");
	private static final int WILD_TICKS = 120;
	private static final Map<UUID, State> STATES = new HashMap<>();

	private static final class State {
		float leak;
		float grip;
		int stage;
		int wild;
		int calm;
		int told = -1;
		float health = -1;
	}

	private Vessel() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Vessel::tick));
	}

	public static boolean bound(ServerPlayer player) {
		return ShinobiData.of(player).masteryOf(KEY) > 0;
	}

	/** Seals the owl inside someone, for good. */
	public static boolean bind(ServerPlayer player) {
		if (bound(player)) {
			return false;
		}
		ShinobiData.of(player).practised(KEY).save(player);
		dev.hollowmoon.tutorial.Lesson.OWL.done(player);
		Payloads.broadcast(player.level(), "owl_wake", player.position(), player.getLookAngle());
		Payloads.send(player, new Payloads.Intro("Nagihane", "The owl under the moon has a new cage: you", 0xFFFFD98A));
		return true;
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new State());
	}

	public static int stage(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		return state == null ? 0 : state.stage;
	}

	public static float leak(ServerPlayer player) {
		return state(player).leak;
	}

	public static float grip(ServerPlayer player) {
		return state(player).grip;
	}

	public static boolean wild(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		return state != null && state.wild > 0;
	}

	private static void wounded(ServerPlayer player, float taken) {
		State state = state(player);
		state.calm = 0;
		if (state.stage == LOOSED) {
			state.grip -= taken;
			return;
		}
		state.leak = Math.min(100, state.leak + taken * 5);
		if (state.leak >= 100 && player.isAlive() && player.getHealth() < player.getMaxHealth() * 0.2F) {
			// Near death the owl does not wait to be asked, and is harder to hold.
			loose(player, 55);
		}
	}

	/** Adds pressure to the seal. */
	public static void press(ServerPlayer player, float amount) {
		if (bound(player)) {
			state(player).leak = Math.clamp(state(player).leak + amount, 0, 100);
		}
	}

	/** The unseal key: lets the owl out when the seal is fully cracked, or folds it away again. */
	public static boolean toggle(ServerPlayer player) {
		State state = state(player);
		if (!bound(player) || !player.isAlive() || player.isSpectator() || state.wild > 0) {
			return false;
		}
		if (state.stage == LOOSED) {
			fold(player);
			player.sendSystemMessage(Component.literal("Nagihane folds her wings.").withStyle(ChatFormatting.AQUA));
			return true;
		}
		if (state.leak < 100) {
			player.sendSystemMessage(Component.literal("The seal holds. Wounds crack it: " + Math.round(state.leak) + " / 100.").withStyle(ChatFormatting.GRAY));
			return false;
		}
		loose(player, 100);
		return true;
	}

	private static void loose(ServerPlayer player, float grip) {
		State state = state(player);
		HandSigns.breakOff(player);
		state.stage = LOOSED;
		dev.hollowmoon.tutorial.Lesson.UNSEAL.done(player);
		state.grip = grip;
		state.leak = 100;
		player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.6F));
		CastContext c = new CastContext(player.level(), player, 1);
		c.show("owl_wake", player.position(), c.flatLook());
		c.after(16, () -> c.burst(player.position().add(0, 1, 0), 9, 14, 1.6));
	}

	/** Back to an ordinary person, seal mended. */
	public static void fold(ServerPlayer player) {
		State state = state(player);
		if (state.stage == LOOSED) {
			Payloads.broadcast(player.level(), "owl_rest", player.position(), player.getLookAngle());
		}
		state.stage = 0;
		state.leak = 0;
		state.wild = 0;
	}

	/** What a loosed attack costs. */
	public static void strain(ServerPlayer player, float amount) {
		state(player).grip -= amount;
	}

	private static void tick(ServerPlayer player) {
		State state = bound(player) ? state(player) : STATES.get(player.getUUID());
		if (state == null) {
			return;
		}
		// Counted from health really lost, so armour protects the seal as well as the skin.
		float lost = state.health - player.getHealth();
		if (lost > 0.01F && bound(player)) {
			wounded(player, lost);
		}
		state.health = player.getHealth();
		AttributeInstance camera = player.getAttribute(Attributes.CAMERA_DISTANCE);
		if (camera != null && camera.hasModifier(ROOM) != (state.stage == LOOSED)) {
			// Seen from behind, seven blocks of owl need more room than one person.
			if (state.stage == LOOSED) {
				camera.addTransientModifier(new AttributeModifier(ROOM, 7, AttributeModifier.Operation.ADD_VALUE));
			} else {
				camera.removeModifier(ROOM);
			}
		}
		if (!player.isAlive() || player.isSpectator()) {
			state.stage = 0;
			state.leak = 0;
			state.wild = 0;
		} else if (state.stage == LOOSED) {
			loosed(player, state);
		} else {
			if (++state.calm > 100) {
				state.leak = Math.max(0, state.leak - 0.12F);
			}
			state.stage = state.leak >= (state.stage == CLOAKED ? CLOAK_FADES : CLOAK_AT) ? CLOAKED : 0;
			if (state.stage == CLOAKED) {
				lend(player, MobEffects.STRENGTH, 0);
				lend(player, MobEffects.SPEED, 0);
				lend(player, MobEffects.JUMP_BOOST, 1);
			}
		}
		int summary = state.stage * 1_000_000 + Math.round(state.leak) * 1000 + Math.round(Math.max(0, state.grip)) + (state.wild > 0 ? 500_000_000 : 0);
		if (summary != state.told && (player.tickCount % 3 == 0 || summary / 1_000_000 != state.told / 1_000_000)) {
			state.told = summary;
			Payloads.toWatchers(player, new Payloads.Owl(player.getId(), state.stage, state.leak, Math.max(0, state.grip), state.wild > 0));
		}
	}

	private static void lend(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int level) {
		player.addEffect(new MobEffectInstance(effect, 10, level, true, false, false));
	}

	private static void loosed(ServerPlayer player, State state) {
		lend(player, MobEffects.STRENGTH, 2);
		lend(player, MobEffects.SPEED, 2);
		lend(player, MobEffects.RESISTANCE, 1);
		lend(player, MobEffects.JUMP_BOOST, 3);
		if (!player.isShiftKeyDown()) {
			lend(player, MobEffects.SLOW_FALLING, 0);
		}
		if (state.wild > 0) {
			rampage(player, state);
			return;
		}
		// Kneeling and breathing steadies the grip; everything else wears it down.
		state.grip = Math.min(100, state.grip + (player.isCrouching() && player.onGround() ? 0.3F : -0.12F));
		if (state.grip <= 0) {
			state.wild = WILD_TICKS;
			player.sendSystemMessage(Component.literal("You lose your grip. Nagihane is flying now, not you.").withStyle(ChatFormatting.RED));
			Payloads.broadcast(player.level(), "owl_wake", player.position(), player.getLookAngle());
		}
	}

	/** The owl hunts whatever is nearest, friend or not. */
	private static void rampage(ServerPlayer player, State state) {
		state.wild--;
		if (state.wild % 24 == 20) {
			CastContext sight = new CastContext(player.level(), player, 1);
			LivingEntity prey = sight.near(player.position(), 20).stream().filter(target -> !(target instanceof Resident) && !(target instanceof SwapLog))
				.min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
			if (prey != null) {
				Vec3 way = prey.getBoundingBox().getCenter().subtract(player.getEyePosition());
				player.lookAt(EntityAnchorArgument.Anchor.EYES, prey.getBoundingBox().getCenter());
				Vec3 push = way.normalize().scale(Math.min(1.3, way.length() * 0.12));
				player.setDeltaMovement(push.x, 0.35, push.z);
				player.syncVelocity = true;
				List<Jutsu> moves = List.copyOf(JutsuRegistry.owl());
				Jutsu move = moves.get(player.getRandom().nextInt(moves.size()));
				move.behavior().cast(new CastContext(player.level(), player, 0.8F, player.getEyePosition(), way.normalize()));
			}
		}
		if (state.wild <= 0) {
			fold(player);
			ShinobiData.of(player).withChakra(0).save(player);
			player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 1));
			player.sendSystemMessage(Component.literal("You wake on the ground with feathers in your hands.").withStyle(ChatFormatting.GRAY));
		}
	}
}
