package dev.hollowmoon.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.ui.ScreenFx;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.seal.Vessel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class ShinobiInput {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(HollowMoon.id("shinobi"));
	public static final KeyMapping CAST = key("cast", InputConstants.KEY_R);
	public static final KeyMapping NEXT = key("next", InputConstants.KEY_G);
	public static final KeyMapping DASH = key("dash", InputConstants.KEY_LALT);
	public static final KeyMapping GUARD = key("guard", InputConstants.KEY_X);
	public static final KeyMapping BLOODLINE = key("bloodline", InputConstants.KEY_V);
	public static final KeyMapping SWAP = key("swap", InputConstants.KEY_Z);
	public static final KeyMapping UNSEAL = key("unseal", InputConstants.KEY_B);
	public static final KeyMapping SCROLL = key("scroll", InputConstants.KEY_J);
	private static final Map<String, int[]> COOLDOWNS = new HashMap<>();
	private static int selected;
	private static int owlSelected;
	private static boolean guarding;

	private ShinobiInput() {
	}

	private static KeyMapping key(String name, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.hollowmoon." + name, code, CATEGORY));
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(ShinobiInput::tick);
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Cooldown.TYPE,
			(payload, context) -> {
				COOLDOWNS.put(payload.jutsu(), new int[] {payload.ticks(), payload.ticks()});
				if (payload.jutsu().equals("dash")) {
					ScreenFx.rush(8);
				}
			});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			COOLDOWNS.clear();
			guarding = false;
		});
	}

	private static void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}
		if (!client.isPaused()) {
			COOLDOWNS.values().removeIf(left -> --left[0] <= 0);
		}
		while (NEXT.consumeClick()) {
			int size = kit().size();
			int step = client.player.isCrouching() ? size - 1 : 1;
			if (loosed()) {
				owlSelected = (owlSelected + step) % size;
			} else {
				selected = (selected + step) % size;
			}
		}
		while (CAST.consumeClick()) {
			if (ClientPlayNetworking.canSend(Payloads.Cast.TYPE)) {
				ClientPlayNetworking.send(new Payloads.Cast(selected().id()));
			}
		}
		if (GUARD.isDown() != guarding && ClientPlayNetworking.canSend(Payloads.Guard.TYPE)) {
			guarding = GUARD.isDown();
			ClientPlayNetworking.send(new Payloads.Guard(guarding));
		}
		while (BLOODLINE.consumeClick()) {
			choose("bloodline");
		}
		while (SWAP.consumeClick()) {
			choose("swap");
		}
		while (UNSEAL.consumeClick()) {
			choose("unseal");
		}
		while (SCROLL.consumeClick()) {
			client.gui.setScreen(new ScrollScreen(ScrollScreen.Tab.PATH));
		}
		while (DASH.consumeClick()) {
			if (ClientPlayNetworking.canSend(Payloads.Dash.TYPE)) {
				ClientPlayNetworking.send(new Payloads.Dash(client.options.keyDown.isDown()));
			}
		}
	}

	private static void choose(String kind) {
		if (ClientPlayNetworking.canSend(Payloads.Choose.TYPE)) {
			ClientPlayNetworking.send(new Payloads.Choose(kind, ""));
		}
	}

	private static boolean loosed() {
		return Watched.ownOwl().stage() == Vessel.LOOSED;
	}

	/** What the cast key can do right now: the player's own techniques, or the owl's. */
	public static List<Jutsu> kit() {
		return List.copyOf(loosed() ? JutsuRegistry.owl() : JutsuRegistry.all());
	}

	public static void select(Jutsu jutsu) {
		selected = Math.max(0, List.copyOf(JutsuRegistry.all()).indexOf(jutsu));
	}

	public static Jutsu selected() {
		return kit().get(loosed() ? owlSelected : selected);
	}

	/** 1 just after casting, falling to 0 when ready. */
	public static float cooldown(String jutsu) {
		int[] left = COOLDOWNS.get(jutsu);
		return left == null ? 0 : left[0] / (float) left[1];
	}
}
