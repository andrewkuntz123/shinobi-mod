package dev.hollowmoon.client.fx;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.fx.effect.*;
import net.minecraft.world.phys.Vec3;

/** Turns an effect name from the server into something to draw. */
public final class FxFactory {
	private FxFactory() {
	}

	public static boolean play(String name, Vec3 origin, Vec3 aim, long seed) {
		if (name.startsWith("bloodline_")) {
			FxEngine.play(new BloodlineAura(name.substring(10), origin, aim, seed));
			return true;
		}
		FxEffect effect = switch (name) {
			case "warning" -> new Warning(origin);
			case "ash_lance" -> new Thornbolt(origin, aim, seed);
			case "glass_burst" -> new GlassBurst(origin, Math.clamp(aim.x, 1, 12), seed);
			case "moonfall_echo" -> new GlassBurst(origin, 9, seed);
			case "moonfall" -> new Moonfall(origin, seed);
			case "thornbolt" -> new Thornbolt(origin, aim, seed);
			case "cinder_bloom" -> new CinderBloom(origin, seed);
			case "crescent_gale" -> new CrescentGale(origin, aim, seed);
			case "lantern_colossus" -> new LanternColossus(origin, aim, seed);
			default -> null;
		};
		if (effect == null) {
			HollowMoon.LOGGER.warn("Unknown effect '{}'", name);
			return false;
		}
		FxEngine.play(effect);
		return true;
	}
}
