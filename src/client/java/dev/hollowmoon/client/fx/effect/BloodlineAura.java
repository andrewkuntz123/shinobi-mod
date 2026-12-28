package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** One awakening per clan: mist rings, iron plates, a starlit thread, or night petals. */
public record BloodlineAura(String clan, Vec3 origin, Vec3 aim, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 2.4;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 1.2, 2.4);
		double open = outExpo(age * 1.4);
		Vec3 ground = origin.add(0, 0.07, 0);
		switch (clan) {
			case "asagiri" -> {
				for (int i = 0; i < 4; i++) {
					double t = Math.max(0, age - i * 0.22);
					double r = 22 * outExpo(t * 0.6);
					double a = Math.max(0, 1 - t * 0.6);
					c.band(FxSurface.FLOW, ground, r, 0, r + 1.5, 2.2, 40, i, color(0x3DD6C8, a), color(0xE8FFF8, 0));
				}
				c.disc(FxSurface.BROKEN_RING, ground, X, Z, 4 * open, color(0x3DD6C8, fade));
			}
			case "kurogane" -> {
				for (int i = 0; i < 18; i++) {
					double a = i * Math.TAU / 6 + (i / 6) * 0.5 + age * 0.8;
					double r = 5 - 3.7 * open;
					Vec3 at = origin.add(Math.cos(a) * r, 0.5 + (i / 6) * 0.75, Math.sin(a) * r);
					Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.48);
					Vec3 up = new Vec3(0, 0.36, 0);
					c.quad(FxSurface.FACET, at.subtract(side).subtract(up), at.subtract(side).add(up), at.add(side).add(up), at.add(side).subtract(up), color(0xE0A64B, fade), color(0xE0A64B, fade));
				}
				c.disc(FxSurface.BROKEN_RING, ground, X, Z, 3.4 * open, color(0xE0A64B, fade));
			}
			case "hoshikawa" -> {
				Vec3 hand = origin.add(0, 1.2, 0);
				Vec3 end = hand.lerp(aim, Math.min(1, age * 7));
				c.beam(FxSurface.BEAM, hand, end, 0.3, 0.3, color(0xB285FF, fade * 0.6), color(0xB285FF, fade * 0.6));
				c.beam(FxSurface.BEAM, hand, end, 0.07, 0.07, color(0xFFFFFF, fade), color(0xFFFFFF, fade));
				for (int i = 0; i < 16; i++) {
					double twinkle = 0.5 + 0.5 * Math.sin(age * 14 + i * 2.3);
					c.shard(hand.lerp(end, i / 15.0), onSphere(seed, i), 0.3 * twinkle, 0.1, age * 5, color(0xEDE6FF, fade));
				}
				c.sprite(FxSurface.BROKEN_RING, end, 1.6 * open, color(0xB285FF, fade));
			}
			default -> {
				for (int i = 0; i < 36; i++) {
					double a = rand(seed, i) * Math.TAU + age * 2.4;
					double r = (0.6 + rand(seed, i + 40) * 3) * (1.2 - 0.6 * open);
					Vec3 at = origin.add(Math.cos(a) * r, rand(seed, i + 80) * 2.6 + age * 0.5, Math.sin(a) * r);
					c.shard(at, new Vec3(-Math.sin(a), 0.4, Math.cos(a)), 0.34, 0.13, age * 6 + i, color(0x5A4BFF, fade));
				}
				c.sprite(FxSurface.GLOW, origin.add(0, 1, 0), 3.5 * open, color(0x2E1FA8, fade * 0.8));
				c.disc(FxSurface.BROKEN_RING, ground, X, Z, 3.6 * open, color(0xDCE4FF, fade));
			}
		}
	}
}
