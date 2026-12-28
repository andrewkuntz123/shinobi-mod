package dev.hollowmoon.jutsu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.phys.Vec3;

/** Two silhouettes stand where they were drawn, and repeat the caster's aimed techniques at reduced power. */
public final class InkDoubles {
	public static final int LIFETIME = 200;
	private static final float SHARE = 0.4F;
	private static final Set<String> REPEATED = Set.of("crescent_gale", "thornbolt", "coilwave", "cinder_bloom");
	private static final Map<UUID, Pair> ACTIVE = new HashMap<>();

	private record Pair(long until, Object level, List<Vec3> feet) {
	}

	private InkDoubles() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUUID()));
	}

	static void cast(CastContext c) {
		Vec3 facing = c.flatLook();
		Vec3 side = new Vec3(-facing.z, 0, facing.x).scale(2.6);
		Vec3 feet = c.caster().position();
		ACTIVE.put(c.caster().getUUID(), new Pair(c.level().getServer().getTickCount() + LIFETIME, c.level(), List.of(feet.add(side), feet.subtract(side))));
		c.show("ink_doubles", feet, facing);
	}

	static void repeat(CastContext c, Jutsu jutsu) {
		Pair pair = ACTIVE.get(c.caster().getUUID());
		if (pair == null || !REPEATED.contains(jutsu.id()) || pair.level != c.level() || pair.until < c.level().getServer().getTickCount()) {
			return;
		}
		Vec3 aim = c.aim(32);
		for (int i = 0; i < pair.feet.size(); i++) {
			Vec3 eye = pair.feet.get(i).add(0, 1.6, 0);
			if (eye.distanceTo(aim) > 1 && eye.distanceTo(c.eye()) < 40) {
				c.after(5 + i * 5, () -> jutsu.behavior().cast(new CastContext(c.level(), c.caster(), c.power() * SHARE, eye, aim.subtract(eye).normalize())));
			}
		}
	}
}
