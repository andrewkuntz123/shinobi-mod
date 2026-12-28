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
