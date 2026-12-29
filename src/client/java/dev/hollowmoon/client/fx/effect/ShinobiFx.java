package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Short effects: footwork, the log swap, and what rivals throw. */
public final class ShinobiFx {
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	private ShinobiFx() {
	}

	/** Leaves, blown out from under someone who is already gone. */
	public record Leap(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1;
		}

		@Override
		public void draw(FxCanvas c, double t) {
			double fade = 1 - t;
			c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.08, 0), X, Z, 2.4 * outExpo(t * 2), color(0xA8F08A, fade));
			c.band(FxSurface.FLOW, origin, 1.9 * outExpo(t * 2), 0, 2.4 * outExpo(t * 2), 0.6, 18, 0, color(0xD8FFC0, fade), color(0x4FA84A, 0));
			for (int i = 0; i < 26; i++) {
				Vec3 n = onSphere(seed, i);
				Vec3 at = origin.add(n.x * 3 * t, 0.2 + Math.abs(n.y) * 2.2 * t - t * t, n.z * 3 * t).subtract(look.scale(1.4 * t));
				Vec3 way = new Vec3(Math.cos(t * 7 + i), 0.3, Math.sin(t * 7 + i)).normalize();
				c.feather(at, way, way.cross(UP).normalize(), 0.32, 0.17, color(i % 4 == 0 ? 0xFFE08A : 0x8FE07A, fade), color(0x4FA84A, fade));
			}
		}
	}

	/** A paper-thin ring when you are ready, a hard pop of smoke-light when it happens. */
	public record Swap(Vec3 origin, boolean ready, long seed) implements FxEffect {
		@Override
		public double duration() {
			return ready ? 1.5 : 0.8;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = age / duration();
			if (ready) {
				for (int i = 0; i < 3; i++) {
					double h = 0.3 + ((k * 2 + i / 3.0) % 1) * 1.7;
					c.disc(FxSurface.BROKEN_RING, origin.add(0, h, 0), X, Z, 0.95, color(0xE8C48A, 0.7 * (1 - k)));
				}
				return;
			}
			c.sprite(FxSurface.GLOW, origin.add(0, 1, 0), 1.8 + 2 * k, color(0xFFF4DC, 0.7 * (1 - k)));
			for (int i = 0; i < 14; i++) {
				double a = i * Math.TAU / 14;
				Vec3 n = new Vec3(Math.cos(a), 0.25 * Math.sin(i * 2.3), Math.sin(a));
				c.beam(FxSurface.BEAM, origin.add(0, 1, 0).add(n.scale(0.5 + 2.2 * outExpo(k * 2))), origin.add(0, 1, 0).add(n.scale(0.9 + 3 * outExpo(k * 2))), 0.09, 0.01, color(0xFFFFFF, 1 - k), color(0xE8C48A, 0));
			}
		}
	}

	/** Fog closes where they stood and opens where they are going. */
	public record MistStep(Vec3 origin, Vec3 to, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.3;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - age / 1.3;
			for (int end = 0; end < 2; end++) {
				Vec3 at = end == 0 ? origin : to;
				double t = Math.max(0, age - end * 0.35);
				for (int i = 0; i < 9; i++) {
					double a = i * Math.TAU / 9 + t * 3;
					double r = end == 0 ? 0.5 + 1.8 * t : Math.max(0.3, 2 - 2.6 * t);
					c.sprite(FxSurface.PUFF, at.add(Math.cos(a) * r, 0.4 + (i % 3) * 0.7, Math.sin(a) * r), 1.15, color(0x9FEFF5, fade * 0.5));
				}
			}
			c.beam(FxSurface.FLOW, origin.add(0, 0.9, 0), to.add(0, 0.9, 0), 0.9 * fade, 0.3, color(0x6FD9E8, fade * 0.8), color(0xFFFFFF, fade * 0.5));
		}
	}

	/** Seven silver needles with bells tied to them. */
	public record Needles(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 0.75;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = look.normalize();
			Vec3 side = way.cross(UP).normalize();
			double fade = 1 - ramp(age, 0.4, 0.75);
			for (int i = -3; i <= 3; i++) {
				Vec3 dir = way.add(side.scale(i * 0.035)).normalize();
				Vec3 at = origin.add(dir.scale(1 + 42 * age - Math.abs(i) * 0.4));
				if (at.distanceTo(origin) > 20) {
					at = origin.add(dir.scale(20));
				}
				c.shard(at, dir, 0.7, 0.05, 0, color(0xFFFFFF, fade));
				c.beam(FxSurface.BEAM, at, at.subtract(dir.scale(5)), 0.07, 0.005, color(0xC9A6FF, fade), color(0xC9A6FF, 0));
				c.sprite(FxSurface.BROKEN_RING, at.subtract(dir.scale(0.5)), 0.16, color(0xFFE08A, fade));
			}
		}
	}

	/** Iron petals tearing up out of the ground in a line. */
	public record IronWave(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.7;
		}

		@Override
		public void tick(double age, double before) {
			if (age < 0.7) {
				ScreenShake.add(origin, 0.09, 18);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = new Vec3(look.x, 0, look.z).normalize();
			for (int step = 1; step <= 6; step++) {
				double t = age - step * 0.1;
				if (t < 0) {
					continue;
				}
				double up = outExpo(t * 5);
				double fade = 1 - ramp(t, 0.35, 0.9);
				Vec3 at = origin.add(way.scale(step * 2)).add(0, 0.05, 0);
				c.disc(FxSurface.GLOW, at, X, Z, 2.2, color(0xD9582E, fade * 0.8));
				for (int i = 0; i < 4; i++) {
					double a = i * Math.TAU / 4 + step;
					Vec3 n = new Vec3(Math.cos(a) * 0.55, 1, Math.sin(a) * 0.55).normalize();
					c.shard(at.add(n.scale(0.9 * up)), n, 1.5 * up, 0.26, a, color(0xC05A36, fade * 0.55));
				}
			}
		}
	}

	/** A long breath, white in the middle. */
	public record KilnBreath(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.3;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = look.normalize();
			Vec3 side = way.cross(UP).normalize();
			Vec3 up = side.cross(way);
			double fade = 1 - ramp(age, 0.9, 1.3);
			double reach = 9 * outExpo(age * 3);
			for (int i = 0; i < 70; i++) {
				double k = (age * 1.9 + rand(seed, i)) % 1;
				double a = rand(seed, i + 80) * Math.TAU + age * 4;
				double r = k * 2.7 * Math.sqrt(rand(seed, i + 160));
				Vec3 at = origin.add(way.scale(0.6 + k * reach)).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
				c.sprite(i % 3 != 0 ? FxSurface.PUFF : FxSurface.GLOW, at, 0.35 + k * 1.15, color(k < 0.25 ? 0xFFF1C8 : k < 0.6 ? 0xFFA63D : 0xE0402A, fade * (1 - k) * 0.5));
			}
			c.beam(FxSurface.MOLTEN, origin.add(way.scale(0.4)), origin.add(way.scale(reach)), 0.2, 2.2, color(0xFFF1C8, fade), color(0xE0402A, fade * 0.3));
		}
	}

	/** The lantern carried in the exam, and the ward lamp in a raid: a flame as tall as what is left of it. */
	public record Lamp(Vec3 origin, double left, boolean ward) implements FxEffect {
		@Override
		public double duration() {
			return ward ? 1.1 : 0.6;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = Math.sin(Math.min(1, age / duration()) * Math.PI);
			double size = (ward ? 2.4 : 0.8) * (0.25 + 0.75 * Math.clamp(left, 0, 1));
			Vec3 at = origin.add(0, ward ? 2.2 : 2.6, 0);
			int warm = left > 0.35 ? 0xFFC46B : 0xFF5A3D;
			c.sprite(FxSurface.GLOW, at, size * 1.6, color(warm, k * 0.8));
			c.beam(FxSurface.FLOW, at.subtract(0, size * 0.5, 0), at.add(0, size, 0), size * 0.4, 0.02, color(0xFFF6DC, k), color(warm, k));
			c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.08, 0), X, Z, ward ? 7 : 1.4, color(warm, k * 0.7));
			if (ward) {
				c.sprite(FxSurface.GLOW, at, size * 2.6, color(warm, k * 0.45));
				c.beam(FxSurface.BEAM, at, at.add(0, 16 * Math.clamp(left, 0, 1), 0), 0.22, 0.04, color(0xFFF6DC, k), color(warm, 0));
				c.beam(FxSurface.FLOW, at.subtract(0, 0.9, 0), at.add(0, 1.6 * size, 0), 0.9, 0.05, color(0xFFF6DC, k), color(warm, k));
				c.band(FxSurface.FACET, at, 1.4, -1.6, 1.4, 1.6, 6, 0.5, color(warm, k * 0.4), color(warm, k * 0.4));
			}
		}
	}
}
