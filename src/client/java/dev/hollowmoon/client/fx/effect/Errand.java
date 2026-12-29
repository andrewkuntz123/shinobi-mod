package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Something in the village is waiting to be done here: a pillar of light that can be seen over the roofs. The server sends it again every two seconds. */
public record Errand(Vec3 origin, int kind) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Y = new Vec3(0, 1, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final double HEIGHT = 64;

	/** Fire, splinter, page, person. */
	private static int tint(int kind) {
		return switch (kind) {
			case 1 -> 0xB47CFF;
			case 2 -> 0xF4EBD0;
			case 3 -> 0x8CFFC4;
			default -> 0xFFC46A;
		};
	}

	@Override
	public double duration() {
		return 2.5;
	}

	@Override
	public double reach() {
		return 260;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		// Two of these overlap for half a second, and add up to one.
		double here = ramp(age, 0, 0.5) * (1 - ramp(age, 2, 2.5));
		int tint = tint(kind);
		// Seen from inside, it would hide what it marks.
		double near = c.clear(origin, 14);
		c.beam(FxSurface.BEAM, origin.add(0, 1.4, 0), origin.add(0, HEIGHT, 0), 0.4 + near * 0.7, 0.2 + near * 0.9, color(tint, here * (0.25 + 0.5 * near)), color(tint, 0));
		c.beam(FxSurface.FLOW, origin.add(0, 1.4, 0), origin.add(0, HEIGHT * 0.6, 0), 0.12 + near * 0.25, 0.1 + near * 0.2, color(0xFFFFFF, here * (0.3 + 0.6 * near)), color(tint, 0));
		c.disc(FxSurface.BROKEN_RING, origin.add(0, 1.6 + 0.2 * Math.sin(age * Math.PI), 0), X, Z, 1.3, color(tint, here));
		c.disc(FxSurface.BROKEN_RING, origin.add(0, 3 + 0.2 * Math.sin(age * Math.PI + 1), 0), Z, X, 0.8, color(0xFFFFFF, here * 0.8));
		c.sprite(FxSurface.GLOW, origin.add(0, 1.2, 0), 1.6 + 2 * near, color(tint, here * 0.45));
	}

	/** And now it is done. */
	public record Done(Vec3 origin, int kind, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 2;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.2, 20);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.5, 2);
			int tint = tint(kind);
			c.beam(FxSurface.BEAM, origin, origin.add(0, 90 * outExpo(age * 2), 0), 2.2 * fade, 0.4, color(tint, fade), color(tint, 0));
			c.sprite(FxSurface.GLOW, origin, 6 * outExpo(age * 4), color(0xFFFFFF, Math.max(0, 1 - age * 2.4)));
			for (int i = 0; i < 3; i++) {
				double t = age - i * 0.12;
				if (t > 0) {
					c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.4 + i * 1.4 * t, 0), X, Z, (5 - i) * outExpo(t * 1.6), color(i == 1 ? 0xFFFFFF : tint, fade));
				}
			}
			for (int i = 0; i < 46; i++) {
				double turn = rand(seed, i) * Math.TAU + age * (2 + 2 * rand(seed, i + 90));
				double r = (0.6 + 3 * rand(seed, i + 50)) * outExpo(age * 1.5);
				Vec3 at = origin.add(Math.cos(turn) * r, age * (2 + 7 * rand(seed, i + 140)), Math.sin(turn) * r);
				if (kind == 2) {
					// Loose sheets.
					Vec3 way = new Vec3(Math.cos(turn), 0.3, Math.sin(turn)).normalize();
					c.feather(at, way, way.cross(Y).normalize(), 0.7, 0.5, color(tint, fade), color(0xFFFFFF, fade));
				} else {
					c.beam(FxSurface.BEAM, at, at.add(0, 0.7, 0), 0.1, 0.02, color(i % 3 == 0 ? 0xFFFFFF : tint, fade), color(tint, 0));
				}
			}
		}
	}
}
