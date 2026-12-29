package dev.hollowmoon.client.fx;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.fx.effect.*;
import dev.hollowmoon.story.Script;
import net.minecraft.world.phys.Vec3;

/** Turns an effect name from the server into something to draw. */
public final class FxFactory {
	private FxFactory() {
	}

	/** @param full the effect's name, and after an @ how many times larger than usual it is */
	public static boolean play(String full, Vec3 origin, Vec3 aim, long seed) {
		int mark = full.indexOf('@');
		String name = mark < 0 ? full : full.substring(0, mark);
		double times = 1;
		try {
			times = mark < 0 ? 1 : Math.clamp(Double.parseDouble(full.substring(mark + 1)), 0.1, 8);
		} catch (NumberFormatException e) {
			HollowMoon.LOGGER.warn("Effect '{}' has no size", full);
		}
		FxSound.play(name, name.equals("thornbolt") || name.equals("coilwave") ? origin.lerp(aim, 0.5) : origin);
		if (name.startsWith("bloodline_")) {
			FxEngine.play(new BloodlineAura(name.substring(10), origin, aim, seed));
			return true;
		}
		switch (name) {
			case "maw_down", "maw_turn", "maw_end", "maw_sun_falls", "maw_sun_bursts" -> FxEngine.drop(MawFight::ofMove);
			default -> {
			}
		}
		FxEffect effect = switch (name) {
			case "eyes_1", "eyes_2", "eyes_3", "eyes_4" -> new PhaseEye(origin, aim, name.charAt(5) - '0', seed);
			case "leap" -> new ShinobiFx.Leap(origin, aim, seed);
			case "swap_ready" -> new ShinobiFx.Swap(origin, true, seed);
			case "swap" -> new ShinobiFx.Swap(origin, false, seed);
			case "mist_step" -> new ShinobiFx.MistStep(origin, aim, seed);
			case "needle_fan" -> new ShinobiFx.Needles(origin, aim, seed);
			case "iron_wave" -> new ShinobiFx.IronWave(origin, aim, seed);
			case "kiln_breath" -> new ShinobiFx.KilnBreath(origin, aim, seed);
			case "wick" -> new ShinobiFx.Lamp(origin, aim.x, false);
			case "ward" -> new ShinobiFx.Lamp(origin, aim.x, true);
			case "owl_wake" -> new OwlWake(origin, aim.multiply(1, 0, 1).normalize(), false, seed);
			case "owl_rest" -> new OwlWake(origin, aim.multiply(1, 0, 1).normalize(), true, seed);
			case "talon_fall" -> new OwlMoves.Talons(origin, aim, seed);
			case "thousand_feathers" -> new OwlMoves.Quills(origin, aim, seed);
			case "hush" -> new OwlMoves.Hush(origin, seed);
			case "heaven_pinwheel" -> new HeavenPinwheel(origin, aim, seed);
			case "sunken_cathedral" -> new SunkenCathedral(origin, aim, seed);
			case "stone_sundial" -> new StoneSundial(origin, aim, seed);
			case "stitched_sky" -> new StitchedSky(origin, seed);
			case "kiln_sun" -> new KilnSun(origin, seed);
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
			case "rift" -> new Maw.Rift(origin, seed);
			case "maw_step" -> new Maw.Step(origin);
			case "maw_land" -> new Maw.Land(origin, seed);
			case "maw_roar" -> new Maw.Roar(origin, aim);
			case "maw_claws" -> new Maw.Claws(origin, aim, seed);
			case "maw_sweep" -> new Maw.Sweep(origin, aim, seed);
			case "maw_charge" -> new Maw.Charge(origin, (Script.FIRES - Script.BREATHES) / 20.0, seed);
			case "maw_burn" -> new Maw.Burn(origin, seed);
			case "maw_splinter" -> new Maw.Splinter(origin, seed);
			case "errand" -> new Errand(origin, (int) aim.x);
			case "errand_done" -> new Errand.Done(origin, (int) aim.x, seed);
			case "maw_blast" -> new Maw.Blast(origin, seed);
			case "maw_bind" -> new Maw.Bind(origin, seed);
			case "maw_sealed" -> new Maw.Sealed(origin, seed);
			case "maw_mark" -> new MawFight.Mark(origin, Math.clamp(aim.x, 1, 20), Math.clamp(aim.y, 0.1, 10), aim.z > 0, seed);
			case "maw_cone" -> new MawFight.Cone(origin, aim);
			case "maw_lane" -> new MawFight.Lane(origin, aim);
			case "maw_wave" -> new MawFight.Wave(origin, seed);
			case "maw_hook" -> new MawFight.Hook(origin, aim, seed);
			case "maw_cut" -> new MawFight.Cut(origin, aim, seed);
			case "maw_down" -> new MawFight.Down(origin, Math.clamp(aim.x, 0.5, 20), seed);
			case "maw_turn" -> new MawFight.Turn(origin, (int) aim.x, seed);
			case "maw_inhale" -> new MawFight.Inhale(origin, aim.x, aim.y, seed);
			case "maw_fire" -> new MawFight.Fire(origin, aim.x, aim.y, seed);
			case "maw_rain" -> new MawFight.Rain(origin, Math.clamp(aim.x, 1, 20), Math.clamp(aim.y, 0.1, 10), seed);
			case "maw_shatter" -> new MawFight.Shatter(origin, seed);
			case "maw_heart" -> new MawFight.Heart(origin, seed);
			case "maw_sun" -> new MawFight.Sun(origin, Math.clamp(aim.x, 1, 60), seed);
			case "maw_sun_falls" -> new MawFight.SunFalls(origin, aim, seed);
			case "maw_sun_bursts" -> new MawFight.SunBursts(origin, seed);
			case "maw_end" -> new MawFight.End(origin, aim, seed);
			case "moon_door" -> new MawFight.Door(origin, seed);
			case "hollow_breath" -> new MawFight.Breath(origin, aim, seed);
			case "shard_lit" -> new Maw.Lit(origin, seed);
			case "raise" -> new Maw.Raise(origin, Math.clamp(aim.x, 1, 60), seed);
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
		FxEngine.play(times == 1 ? effect : new Enlarged(effect, times));
		return true;
	}
}
