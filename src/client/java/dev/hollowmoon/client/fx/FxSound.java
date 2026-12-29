package dev.hollowmoon.client.fx;

import dev.hollowmoon.HollowMoon;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Layers of sound for each effect, timed to its visual beats. The recordings are Minecraft's own, repitched. */
public final class FxSound {
	public record Cue(String sound, int delay, float volume, float pitch) {
	}

	public static final Map<String, List<Cue>> CUES = Map.ofEntries(
		Map.entry("sign_0", List.of(cue("chime", 0, 0.45, 1.0), cue("sweep", 0, 0.35, 1.7))),
		Map.entry("sign_1", List.of(cue("chime", 0, 0.45, 1.2), cue("sweep", 0, 0.35, 1.8))),
		Map.entry("sign_2", List.of(cue("chime", 0, 0.45, 1.35), cue("sweep", 0, 0.35, 1.9))),
		Map.entry("sign_3", List.of(cue("chime", 0, 0.45, 1.6), cue("sweep", 0, 0.35, 2.0))),
		Map.entry("sign_4", List.of(cue("chime", 0, 0.5, 1.8), cue("sweep", 0, 0.35, 2.0))),
		Map.entry("eyes_1", List.of(cue("charge", 0, 0.8, 1.6), cue("hollow", 3, 0.7, 1.5), cue("chime", 5, 0.9, 0.7))),
		Map.entry("eyes_2", List.of(cue("charge", 0, 0.8, 1.6), cue("hollow", 3, 0.7, 1.3), cue("chime", 5, 0.9, 0.7))),
		Map.entry("eyes_3", List.of(cue("charge", 0, 0.8, 1.6), cue("hollow", 3, 0.7, 1.1), cue("chime", 5, 0.9, 0.7))),
		Map.entry("eyes_4", List.of(cue("charge", 0, 0.8, 1.6), cue("hollow", 3, 0.7, 0.9), cue("chime", 5, 0.9, 0.7))),
		Map.entry("leap", List.of(cue("gale", 0, 0.7, 1.7), cue("sweep", 0, 0.6, 1.3))),
		Map.entry("swap_ready", List.of(cue("chime", 0, 0.5, 1.5))),
		Map.entry("swap", List.of(cue("ink", 0, 1, 1.5), cue("stone", 1, 0.8, 1.5))),
		Map.entry("mist_step", List.of(cue("ink", 0, 0.8, 0.8), cue("tide", 2, 0.5, 1.6))),
		Map.entry("needle_fan", List.of(cue("sweep", 0, 0.8, 1.8), cue("bell", 1, 0.5, 2.0))),
		Map.entry("iron_wave", List.of(cue("slam", 0, 0.9, 0.9), cue("stone", 3, 0.9, 0.8), cue("stone", 8, 0.9, 1.0))),
		Map.entry("kiln_breath", List.of(cue("ember", 0, 1, 0.7), cue("gale", 1, 0.7, 0.6))),
		Map.entry("owl_wake", List.of(cue("charge", 0, 1.2, 0.5), cue("hollow", 6, 1, 0.5), cue("gale", 15, 1.4, 0.5), cue("blast", 16, 1.4, 0.5), cue("bell", 16, 1, 0.6))),
		Map.entry("owl_rest", List.of(cue("gale", 0, 0.8, 0.8), cue("chime", 4, 0.8, 0.6))),
		Map.entry("talon_fall", List.of(cue("gale", 0, 1, 0.7), cue("slam", 9, 1.3, 0.7), cue("glass", 9, 0.9, 0.6))),
		Map.entry("thousand_feathers", List.of(cue("gale", 0, 1, 1.0), cue("sweep", 4, 0.8, 1.6), cue("sweep", 9, 0.8, 1.8), cue("sweep", 14, 0.8, 1.6), cue("sweep", 19, 0.8, 1.8), cue("sweep", 24, 0.8, 1.5))),
		Map.entry("hush", List.of(cue("hollow", 0, 1.2, 0.4), cue("chime", 8, 0.5, 0.5), cue("glass", 48, 1.3, 0.5), cue("blast", 48, 1.1, 0.7))),
		Map.entry("heaven_pinwheel", List.of(cue("charge", 0, 0.8, 1.5), cue("gale", 6, 1.2, 0.8), cue("gale", 16, 1.2, 0.95), cue("gale", 26, 1.2, 1.1), cue("gale", 36, 1.2, 1.25), cue("gale", 46, 1, 1.4))),
		Map.entry("sunken_cathedral", List.of(cue("tide", 0, 1.2, 0.5), cue("tide", 10, 1.1, 0.7), cue("bell", 24, 1.1, 0.7), cue("bell", 38, 1.1, 0.7), cue("tide", 50, 1.2, 0.6), cue("blast", 58, 1.3, 0.6), cue("glass", 58, 1.2, 0.6))),
		Map.entry("stone_sundial", List.of(cue("stone", 0, 1.2, 0.5), cue("slam", 2, 1, 0.5), cue("slam", 24, 0.8, 1.0), cue("slam", 30, 0.8, 1.05), cue("slam", 36, 0.8, 1.1), cue("slam", 42, 0.8, 1.15), cue("slam", 48, 0.8, 1.2), cue("slam", 54, 0.8, 1.25), cue("bell", 60, 1.2, 0.5), cue("blast", 68, 1.4, 0.5), cue("stone", 68, 1.3, 0.6))),
		Map.entry("stitched_sky", List.of(cue("charge", 0, 1.2, 0.6), cue("bolt", 16, 1, 1.0), cue("bolt", 22, 0.9, 1.15), cue("bolt", 28, 0.9, 1.05), cue("bolt", 34, 0.9, 1.25), cue("bolt", 40, 0.9, 1.1), cue("bolt", 46, 0.9, 1.35), cue("bolt", 52, 0.9, 1.45), cue("charge", 58, 1.2, 1.5), cue("blast", 66, 1.5, 0.7), cue("bolt", 66, 1.4, 0.5))),
		Map.entry("kiln_sun", List.of(cue("ember", 0, 1.2, 0.5), cue("charge", 6, 1.2, 0.5), cue("ember", 24, 1.2, 0.6), cue("charge", 40, 1.3, 0.8), cue("glass", 56, 1.1, 0.5), cue("blast", 68, 1.6, 0.4), cue("blast", 71, 1.4, 0.6), cue("ember", 74, 1.2, 0.5))),
		Map.entry("standstill", List.of(cue("bell", 0, 1.1, 1.6), cue("hollow", 2, 0.8, 0.5))),
		Map.entry("beast_call", List.of(cue("charge", 0, 1, 0.7), cue("chime", 4, 0.8, 0.8), cue("chime", 10, 0.8, 1.0), cue("chime", 16, 0.8, 1.3), cue("blast", 24, 1.2, 0.6), cue("slam", 24, 1.2, 0.5))),
		Map.entry("contract", List.of(cue("ink", 0, 1, 0.8), cue("bell", 6, 0.8, 1.2))),
		Map.entry("beast_leave", List.of(cue("ink", 0, 1, 1.1), cue("chime", 2, 0.8, 0.7))),
		Map.entry("moth_dust", List.of(cue("ember", 8, 0.8, 1.5), cue("chime", 0, 0.5, 1.8))),
		Map.entry("moth_mend", List.of(cue("chime", 0, 0.5, 1.4))),
		Map.entry("clash", List.of(cue("bolt", 0, 1.2, 0.7), cue("charge", 2, 1.2, 0.9), cue("bolt", 16, 0.8, 1.1), cue("charge", 24, 1.2, 1.3), cue("bolt", 32, 0.8, 1.4))),
		Map.entry("clash_end", List.of(cue("blast", 0, 1.4, 0.6), cue("glass", 0, 1, 0.7), cue("slam", 1, 1.2, 0.8))),
		Map.entry("crescent_gale", List.of(cue("gale", 0, 1, 1.2), cue("gale", 4, 0.8, 1.4), cue("gale", 8, 0.8, 1.6), cue("sweep", 0, 0.8, 0.7))),
		Map.entry("thornbolt", List.of(cue("bolt", 1, 1, 1.5), cue("glass", 3, 0.5, 1.6))),
		Map.entry("ash_lance", List.of(cue("bolt", 0, 0.7, 0.8), cue("ember", 0, 0.8, 0.8))),
		Map.entry("cinder_bloom", List.of(cue("ember", 0, 1, 0.6), cue("ember", 16, 0.8, 0.9), cue("blast", 32, 1, 1.1), cue("blast", 40, 0.9, 1.3), cue("blast", 48, 0.9, 1.0), cue("blast", 53, 1, 0.8))),
		Map.entry("moonfall", List.of(cue("charge", 0, 1, 0.8), cue("chime", 8, 1, 0.6), cue("chime", 24, 1, 0.8), cue("chime", 38, 1, 1.1), cue("hollow", 55, 1.2, 0.6), cue("blast", 56, 1.2, 0.5))),
		Map.entry("lantern_colossus", List.of(cue("bell", 0, 1.2, 0.5), cue("charge", 6, 1, 0.6), cue("ember", 20, 1, 0.5), cue("slam", 44, 1.2, 0.7), cue("slam", 72, 1.2, 0.7), cue("slam", 100, 1.2, 0.7), cue("slam", 128, 1.2, 0.7), cue("slam", 156, 1.2, 0.6))),
		Map.entry("coilwave", List.of(cue("tide", 0, 1, 1.1), cue("tide", 7, 0.8, 0.7))),
		Map.entry("basalt_crown", List.of(cue("slam", 0, 1, 0.6), cue("stone", 4, 1, 0.7), cue("blast", 60, 1, 0.9), cue("stone", 60, 1, 0.9))),
		Map.entry("ink_doubles", List.of(cue("ink", 0, 1, 0.7), cue("chime", 3, 0.7, 0.5))),
		Map.entry("slash_1", List.of(cue("sweep", 0, 0.7, 1.1))),
		Map.entry("slash_2", List.of(cue("sweep", 0, 0.7, 1.3))),
		Map.entry("slash_3", List.of(cue("sweep", 0, 0.8, 1.5))),
		Map.entry("finisher", List.of(cue("sweep", 0, 1, 0.7), cue("slam", 1, 0.9, 1.2))),
		Map.entry("guard_spark", List.of(cue("guard", 0, 0.9, 1.2))),
		Map.entry("guard_break", List.of(cue("glass", 0, 1, 0.6), cue("guard", 0, 1, 0.6))),
		Map.entry("afterimage", List.of(cue("ink", 0, 1, 1.4), cue("chime", 0, 0.9, 1.5))),
		Map.entry("warning", List.of(cue("chime", 0, 0.7, 1.9))),
		Map.entry("glass_burst", List.of(cue("chime", 0, 0.8, 0.7), cue("glass", 20, 1.1, 0.8), cue("slam", 20, 0.7, 1.4))),
		Map.entry("moonfall_echo", List.of(cue("hollow", 0, 1.2, 0.8), cue("glass", 20, 1.2, 0.5))),
		Map.entry("toll", List.of(cue("bell", 0, 1.5, 0.45), cue("bell", 0, 1, 0.9))),
		Map.entry("undertow", List.of(cue("tide", 0, 1, 0.5))),
		Map.entry("null_step", List.of(cue("ink", 0, 1, 0.5))),
		Map.entry("null_lance", List.of(cue("hollow", 0, 0.7, 1.4), cue("bolt", 0, 0.6, 0.6))),
		Map.entry("eclipse", List.of(cue("bell", 0, 1.5, 0.35), cue("charge", 0, 1.3, 0.5), cue("hollow", 60, 1.4, 0.4), cue("blast", 60, 1.4, 0.45))),
		Map.entry("rift", List.of(cue("wake", 0, 2, 0.5), cue("boom", 14, 2, 0.5), cue("growl", 34, 2, 0.5))),
		Map.entry("maw_step", List.of(cue("quake", 0, 1.4, 0.6))),
		Map.entry("maw_land", List.of(cue("quake", 0, 3, 0.4), cue("boom", 1, 2, 0.6))),
		Map.entry("maw_roar", List.of(cue("roar", 0, 3, 0.6), cue("growl", 4, 3, 0.45))),
		Map.entry("maw_claws", List.of(cue("growl", 0, 2, 0.8), cue("quake", 0, 2.5, 0.7), cue("quake", 5, 2, 0.5))),
		Map.entry("maw_sweep", List.of(cue("quake", 0, 3, 0.5), cue("quake", 4, 2, 0.8), cue("boom", 5, 1.5, 0.8))),
		Map.entry("maw_charge", List.of(cue("wake", 0, 3, 0.55), cue("growl", 10, 2, 0.4))),
		Map.entry("maw_burn", List.of(cue("boom", 0, 3, 0.5), cue("roar", 2, 3, 0.7), cue("ember", 8, 3, 0.5), cue("boom", 14, 2, 0.7), cue("ember", 26, 3, 0.6), cue("boom", 34, 2, 0.6))),
		Map.entry("maw_splinter", List.of(cue("glass", 9, 2, 0.6), cue("quake", 9, 1.4, 0.9))),
		Map.entry("errand_done", List.of(cue("chime", 0, 1.4, 0.9), cue("ember", 0, 1.2, 1.1), cue("chime", 6, 1.4, 1.3))),
		Map.entry("maw_blast", List.of(cue("quake", 0, 3, 0.35), cue("boom", 0, 3, 0.4), cue("quake", 8, 2, 0.6))),
		Map.entry("maw_bind", List.of(cue("wake", 0, 2, 1.1), cue("roar", 16, 3, 0.8), cue("growl", 44, 2, 0.7))),
		Map.entry("maw_sealed", List.of(cue("boom", 0, 3, 0.8), cue("wake", 4, 1.5, 0.4))),
		Map.entry("maw_mark", List.of(cue("chime", 0, 1.6, 0.6))),
		Map.entry("maw_cone", List.of(cue("growl", 0, 3, 0.9), cue("sweep", 12, 2, 0.5))),
		Map.entry("maw_lane", List.of(cue("growl", 0, 3, 0.6), cue("stone", 4, 2, 0.6), cue("stone", 10, 2, 0.7), cue("growl", 18, 3, 0.9))),
		Map.entry("maw_wave", List.of(cue("quake", 0, 3, 0.6), cue("hollow", 0, 2.5, 0.7))),
		Map.entry("maw_hook", List.of(cue("sweep", 0, 2, 0.5), cue("slam", 4, 2.2, 0.8), cue("glass", 4, 1.6, 0.6))),
		Map.entry("maw_cut", List.of(cue("glass", 0, 3, 0.5), cue("roar", 3, 3, 0.9), cue("blast", 0, 2, 0.8))),
		Map.entry("maw_down", List.of(cue("quake", 2, 3, 0.5), cue("growl", 4, 3, 0.4), cue("bell", 6, 2.5, 1.4))),
		Map.entry("maw_turn", List.of(cue("boom", 0, 3, 0.5), cue("quake", 2, 3, 0.4), cue("hollow", 6, 3, 0.4))),
		Map.entry("maw_inhale", List.of(cue("wake", 0, 3, 0.6), cue("charge", 6, 2.5, 0.5), cue("charge", 26, 3, 0.8))),
		Map.entry("maw_fire", List.of(cue("boom", 0, 3, 0.6), cue("roar", 2, 3, 0.7), cue("ember", 10, 3, 0.5), cue("boom", 20, 2.5, 0.8), cue("ember", 32, 3, 0.6), cue("boom", 42, 2, 0.9))),
		Map.entry("maw_rain", List.of(cue("gale", 0, 0.9, 0.6), cue("glass", 26, 1.6, 0.8), cue("slam", 26, 1.2, 1))),
		Map.entry("maw_shatter", List.of(cue("glass", 0, 3, 0.5), cue("stone", 0, 3, 0.6), cue("quake", 1, 2, 0.8))),
		Map.entry("maw_heart", List.of(cue("glass", 0, 3, 0.7), cue("blast", 0, 2, 1.1), cue("chime", 2, 2, 0.5))),
		Map.entry("maw_sun", List.of(cue("wake", 0, 3, 0.4), cue("bell", 10, 3, 0.4), cue("charge", 40, 3, 0.5), cue("bell", 110, 3, 0.45), cue("bell", 210, 3, 0.5), cue("charge", 260, 3, 0.7), cue("bell", 300, 3, 0.6), cue("bell", 340, 3, 0.7), cue("bell", 360, 3, 0.8))),
		Map.entry("maw_sun_falls", List.of(cue("gale", 0, 3, 0.4), cue("boom", 12, 3, 0.4), cue("roar", 16, 3, 0.7))),
		Map.entry("maw_sun_bursts", List.of(cue("boom", 0, 3, 0.35), cue("quake", 0, 3, 0.35), cue("ember", 4, 3, 0.4), cue("boom", 10, 3, 0.5))),
		Map.entry("maw_end", List.of(cue("bell", 0, 3, 0.5), cue("wake", 4, 3, 1.1), cue("roar", 14, 3, 0.8), cue("growl", 50, 3, 0.7), cue("charge", 60, 3, 0.6), cue("roar", 80, 3, 1.1), cue("boom", 120, 3, 0.6), cue("bell", 122, 3, 0.8), cue("chime", 134, 2, 0.8), cue("chime", 146, 2, 1.2))),
		Map.entry("moon_door", List.of(cue("hollow", 0, 1.4, 0.7), cue("chime", 4, 1, 0.7), cue("chime", 10, 1, 1.1))),
		Map.entry("hollow_breath", List.of(cue("wake", 0, 1, 1), cue("charge", 0, 1.2, 0.8), cue("boom", 18, 1.6, 0.8), cue("ember", 22, 1.4, 0.5), cue("ember", 36, 1.4, 0.6), cue("blast", 50, 1.4, 0.7))),
		Map.entry("shard_lit", List.of(cue("wake", 0, 1.5, 1.3), cue("bell", 20, 1.2, 0.8), cue("chime", 26, 1.2, 0.8), cue("chime", 32, 1.2, 1.2))),
		Map.entry("raise", List.of(cue("stone", 0, 0.9, 1.2), cue("chime", 6, 0.7, 1.0), cue("stone", 20, 0.8, 1.3))),
		Map.entry("ink_cloud", List.of(cue("ink", 0, 1, 0.9))));

	private static final List<Cue> BLOODLINE = List.of(cue("charge", 0, 0.9, 1.3), cue("chime", 2, 0.9, 0.9));

	private FxSound() {
	}

	private static Cue cue(String sound, int delay, double volume, double pitch) {
		return new Cue(sound, delay, (float) volume, (float) pitch);
	}

	public static void play(String effect, Vec3 at) {
		List<Cue> cues = effect.startsWith("bloodline_") ? BLOODLINE : CUES.getOrDefault(effect, List.of());
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		for (Cue cue : cues) {
			SimpleSoundInstance sound = new SimpleSoundInstance(SoundEvent.createVariableRangeEvent(HollowMoon.id(cue.sound)), SoundSource.PLAYERS,
				cue.volume, cue.pitch, SoundInstance.createUnseededRandom(), at.x, at.y, at.z);
			if (cue.delay == 0) {
				client.getSoundManager().play(sound);
			} else {
				client.getSoundManager().playDelayed(sound, cue.delay);
			}
		}
	}
}
