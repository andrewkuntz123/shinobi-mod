package dev.hollowmoon.client.state;

import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.fx.FxSound;
import dev.hollowmoon.client.fx.effect.ClashFx;
import dev.hollowmoon.client.ui.ScreenFx;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.jutsu.Sign;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.world.Chapter;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** What the server has said about the people in view: who is weaving signs, whose eyes are open, and our own clash. */
public final class Watched {
	/** Signs in progress. */
	public static final class Weave {
		public final Jutsu jutsu;
		public final int length;
		private int ticks;
		private int heard = -1;

		private Weave(Jutsu jutsu, int length) {
			this.jutsu = jutsu;
			this.length = length;
		}

		/** Runs from 0 to the number of signs. The whole part is the current sign. */
		public float progress(float partial) {
			return Math.min(jutsu.signs().size() - 0.001F, (ticks + partial) / length * jutsu.signs().size());
		}

		public Sign sign(float partial) {
			return jutsu.signs().get((int) progress(partial));
		}
	}

	private static final Map<Integer, Weave> WEAVES = new HashMap<>();
	/** The sealed owl as it shows in someone: 0 hidden, 1 a mantle of feathers, 2 loose. */
	public record OwlState(int stage, float leak, float grip, boolean wild) {
		private static final OwlState NONE = new OwlState(0, 0, 0, false);
	}

	private static final Map<Integer, Integer> EYES = new HashMap<>();
	private static final Map<Integer, OwlState> OWLS = new HashMap<>();
	private static final Map<Integer, Integer> WALLS = new HashMap<>();
	private static Payloads.Village village = new Payloads.Village(Chapter.COMPLETE + 1, 0, 0);
	private static float balance;
	private static int clashTicks;
	private static Object level;

	private Watched() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Weave.TYPE, (payload, context) -> weave(payload.entity(), payload.jutsu(), payload.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Eyes.TYPE, (payload, context) -> eyes(payload.entity(), payload.phase()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Owl.TYPE, (payload, context) ->
			OWLS.put(payload.entity(), new OwlState(payload.stage(), payload.leak(), payload.grip(), payload.wild())));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Striding.TYPE, (payload, context) -> {
			if (payload.mode() == 0) {
				WALLS.remove(payload.entity());
			} else {
				WALLS.put(payload.entity(), payload.mode());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.ClashState.TYPE, (payload, context) -> {
			balance = payload.balance();
			clashTicks = payload.ticks();
			if (clashTicks == 0) {
				FxEngine.drop(effect -> effect instanceof ClashFx);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Village.TYPE, (payload, context) -> village = payload);
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Intro.TYPE, (payload, context) -> ScreenFx.introduce(payload.title(), payload.line(), payload.color()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
		ClientTickEvents.END_CLIENT_TICK.register(Watched::tick);
	}

	private static void clear() {
		WEAVES.clear();
		EYES.clear();
		OWLS.clear();
		WALLS.clear();
		clashTicks = 0;
	}

	public static void weave(int entity, String id, int ticks) {
		Jutsu jutsu = JutsuRegistry.get(id);
		if (ticks <= 0 || jutsu == null) {
			WEAVES.remove(entity);
		} else {
			WEAVES.put(entity, new Weave(jutsu, ticks));
		}
	}

	public static void eyes(int entity, int phase) {
		boolean changed = !Integer.valueOf(phase).equals(EYES.getOrDefault(entity, 0));
		if (phase == 0) {
			EYES.remove(entity);
		} else {
			EYES.put(entity, phase);
		}
		if (changed && isSelf(entity)) {
			ScreenFx.blink();
		}
	}

	private static boolean isSelf(int entity) {
		Minecraft client = Minecraft.getInstance();
		return client.player != null && client.player.getId() == entity;
	}

	private static void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			clear();
		}
		if (client.level == null || client.isPaused()) {
			return;
		}
		if (clashTicks > 0) {
			clashTicks--;
		}
		WEAVES.entrySet().removeIf(entry -> {
			Weave weave = entry.getValue();
			Entity entity = client.level.getEntity(entry.getKey());
			int sign = (int) weave.progress(0);
			if (entity != null && sign != weave.heard) {
				weave.heard = sign;
				FxSound.play("sign_" + Math.min(4, sign), entity.position().add(0, 1.2, 0));
			}
			boolean done = ++weave.ticks >= weave.length;
			if (done && isSelf(entry.getKey())) {
				ScreenFx.rush(9);
			}
			return done || entity == null;
		});
	}

	public static Weave weaveOf(int entity) {
		return WEAVES.get(entity);
	}

	public static Map<Integer, Weave> weaves() {
		return WEAVES;
	}

	public static Map<Integer, Integer> openEyes() {
		return EYES;
	}

	public static Map<Integer, OwlState> owls() {
		return OWLS;
	}

	public static OwlState owlOf(int entity) {
		return OWLS.getOrDefault(entity, OwlState.NONE);
	}

	public static OwlState ownOwl() {
		Minecraft client = Minecraft.getInstance();
		return client.player == null ? OwlState.NONE : owlOf(client.player.getId());
	}

	public static Map<Integer, Integer> walls() {
		return WALLS;
	}

	/** Phase of the player's own open eyes, or 0. */
	public static int ownEyes() {
		Minecraft client = Minecraft.getInstance();
		return client.player == null ? 0 : EYES.getOrDefault(client.player.getId(), 0);
	}

	/** Which rebuilding chapter the village is on, see {@link Chapter}. */
	public static int stage() {
		return village.stage();
	}

	public static int progress(int task) {
		return task == 0 ? village.first() : village.second();
	}

	public static boolean clashing() {
		return clashTicks > 0;
	}

	public static float balance() {
		return balance;
	}
}
