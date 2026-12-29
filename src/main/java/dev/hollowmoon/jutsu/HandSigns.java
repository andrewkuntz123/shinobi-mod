package dev.hollowmoon.jutsu;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

/** The moment between deciding on a technique and releasing it. Raising guard breaks it off and returns half the chakra. */
public final class HandSigns {
	private static final Map<UUID, Weave> ACTIVE = new HashMap<>();

	private record Weave(Jutsu jutsu, Object level) {
	}

	private HandSigns() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUUID()));
	}

	public static boolean busy(ServerPlayer player) {
		return ACTIVE.containsKey(player.getUUID());
	}

	static void begin(ServerPlayer player, Jutsu jutsu, int ticks, Runnable release) {
		Weave weave = new Weave(jutsu, player.level());
		ACTIVE.put(player.getUUID(), weave);
		Payloads.toWatchers(player, new Payloads.Weave(player.getId(), jutsu.id(), ticks));
		ServerScheduler.after(ticks, () -> {
			// A newer or broken weave must not be released by an old timer.
			if (ACTIVE.get(player.getUUID()) != weave) {
				return;
			}
			ACTIVE.remove(player.getUUID());
			if (player.isAlive() && !player.isRemoved() && player.level() == weave.level) {
				release.run();
			}
		});
	}

	public static void breakOff(ServerPlayer player) {
		Weave weave = ACTIVE.remove(player.getUUID());
		if (weave != null) {
			ShinobiData data = ShinobiData.of(player);
			data.withChakra(data.chakra() + weave.jutsu.cost() / 2).save(player);
			Payloads.toWatchers(player, new Payloads.Weave(player.getId(), weave.jutsu.id(), 0));
		}
	}
}
