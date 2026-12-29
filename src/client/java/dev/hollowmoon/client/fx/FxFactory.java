package dev.hollowmoon.client.fx;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.fx.effect.*;
import net.minecraft.world.phys.Vec3;

/** Turns an effect name from the server into something to draw. */
public final class FxFactory {
	private FxFactory() {
	}

	public static boolean play(String name, Vec3 origin, Vec3 aim, long seed) {
		FxSound.play(name, name.equals("thornbolt") || name.equals("coilwave") ? origin.lerp(aim, 0.5) : origin);
		if (name.startsWith("bloodline_")) {
			FxEngine.play(new BloodlineAura(name.substring(10), origin, aim, seed));
			return true;
		}
		FxEffect effect = switch (name) {
			case "eyes_1", "eyes_2", "eyes_3", "eyes_4" -> new PhaseEye(origin, aim, name.charAt(5) - '0', seed);
			case "standstill" -> new Standstill(origin, aim, seed);
			case "beast_call" -> new BeastCall(origin, seed);
			case "contract" -> new SealMark(origin, false, seed);
			case "beast_leave" -> new SealMark(origin, true, seed);
			case "moth_dust" -> new MothDust(origin, aim, false, seed);
			case "moth_mend" -> new MothDust(aim, origin, true, seed);
			case "clash" -> new ClashFx(origin, aim, (int) (seed >> 32), (int) seed, seed);
			case "clash_end" -> new ClashEnd(origin, aim, (int) (seed >> 32), (int) seed, seed);
			case "slash_1", "slash_2", "slash_3" -> new Slash(origin, aim, name.charAt(6) - '0', seed);
			case "finisher" -> new Slash(origin, aim, 4, seed);
			case "guard_spark" -> new GuardFlash(origin, aim, false, seed);
			case "guard_break" -> new GuardFlash(origin, aim, true, seed);
			case "afterimage" -> new Afterimage(origin, aim, seed);
			case "ink_cloud" -> new InkCloud(origin, seed);
			case "toll" -> new Toll(origin, Math.clamp(aim.x, 1, 30));
			case "undertow" -> new Undertow(origin, Math.clamp(aim.x, 1, 30), seed);
			case "null_step" -> new Afterimage(origin, aim, seed);
			case "null_lance" -> new NullLance(origin, aim, seed);
			case "eclipse" -> new Eclipse(origin, Math.clamp(aim.x, 1, 20), seed);
			case "coilwave" -> new Coilwave(origin, aim, seed);
			case "basalt_crown" -> new BasaltCrown(origin, seed);
			case "ink_doubles" -> new InkDoublesFx(origin, aim, seed);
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
