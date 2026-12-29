package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;
import static dev.hollowmoon.client.fx.effect.Maw.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.moon.InnerMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The fight inside the moon. Red on the ground always means "not here", and it fills up until the blow lands. */
public final class MawFight {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Y = new Vec3(0, 1, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	static final int DANGER = 0xFF2E4E;
	private static final int EMBER = 0xFF9A5A;
	private static final int WHITE = 0xFFFFFF;
	/** Where the bright line of a ring lies within its square. */
	private static final double LINE = 0.82;
	private static final double LOW = 0.14;

	/** Whether it is in its last phase, when its light turns red. */
	static boolean rage;

	private MawFight() {
	}

	/** One of its three colours, or what that colour becomes in the last phase. */
	static int hue(int rgb) {
		return !rage ? rgb : rgb == VOID ? DANGER : rgb == COLD ? EMBER : 0xFFDCC8;
	}

	/** Whether this belongs to a move, and ends with it when the move is broken off. */
	public static boolean ofMove(FxEffect effect) {
		return effect instanceof Sun || effect instanceof Lane || effect instanceof Cone || effect instanceof Inhale || effect instanceof Fire || effect instanceof Mark;
	}

	private static Vec3 flat(double yaw) {
		return Vec3.directionFromRotation(0, (float) yaw);
	}

	private static Vec3 around(Vec3 at, double angle, double r, double y) {
		return at.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
	}

	/** A circle on the ground whose inside fills as time runs out. */
	private static void circle(FxCanvas c, Vec3 at, double r, double k, double alpha) {
		Vec3 low = at.add(0, LOW, 0);
		double beat = 0.8 + 0.2 * Math.sin(k * k * 40);
		c.disc(FxSurface.GLOW, low, X, Z, r * 1.5, color(DANGER, 0.5 * alpha));
		c.disc(FxSurface.GLOW, low.add(0, 0.02, 0), X, Z, r * 1.7 * k, color(EMBER, 0.85 * alpha * beat));
		c.band(FxSurface.BEAM, low, r - 0.14, 0, r + 0.14, 0, 40, 0, color(DANGER, alpha), color(DANGER, alpha));
		c.band(FxSurface.BEAM, low, r * k - 0.1, 0.02, r * k + 0.1, 0.02, 40, 0, color(WHITE, alpha), color(WHITE, alpha));
		c.band(FxSurface.FLOW, low, r, 0, r, 0.8 + r * 0.08, 40, k, color(DANGER, 0.7 * alpha), color(DANGER, 0));
	}

	/** @param big whether the whole beast is coming down on it */
	public record Mark(Vec3 origin, double radius, double seconds, boolean big, long seed) implements FxEffect {
		@Override
		public double duration() {
			return seconds;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = age / seconds;
			circle(c, origin, radius, k, ramp(age, 0, 0.12));
			if (big) {
				for (int i = 0; i < 16; i++) {
					double fall = (k * 2.2 + rand(seed, i)) % 1;
					Vec3 at = around(origin, i * Math.TAU / 16, radius * (1 - 0.3 * k), 40 * (1 - fall));
					c.beam(FxSurface.BEAM, at, at.add(0, 7, 0), 0.12, 0.02, color(DANGER, 0.9 * k), color(DANGER, 0));
				}
			}
		}
	}

	/** The ground its claws will cross. */
	public record Cone(Vec3 origin, Vec3 aim) implements FxEffect {
		@Override
		public double duration() {
			return aim.length();
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = Math.min(1, age / duration());
			double middle = Math.atan2(aim.z, aim.x);
			int parts = 18;
			Vec3 low = origin.add(0, LOW, 0);
			for (int i = 0; i < parts; i++) {
				double a = middle + WakingMaw.CONE_WIDTH * (2.0 * i / parts - 1);
				double b = middle + WakingMaw.CONE_WIDTH * (2.0 * (i + 1) / parts - 1);
				c.quad(FxSurface.BEAM, around(low, a, 5, 0), around(low, b, 5, 0), around(low, b, WakingMaw.CONE_REACH, 0), around(low, a, WakingMaw.CONE_REACH, 0), color(DANGER, 0.25), color(DANGER, 0.6));
				double r = 5 + (WakingMaw.CONE_REACH - 5) * k;
				c.beam(FxSurface.BEAM, around(low, a, r, 0.05), around(low, b, r, 0.05), 0.35, 0.35, color(WHITE, 0.95), color(WHITE, 0.95));
				c.beam(FxSurface.BEAM, around(low, a, WakingMaw.CONE_REACH, 0.05), around(low, b, WakingMaw.CONE_REACH, 0.05), 0.4, 0.4, color(DANGER, 1), color(DANGER, 1));
			}
			for (int side = -1; side <= 1; side += 2) {
				double a = middle + side * WakingMaw.CONE_WIDTH;
				c.beam(FxSurface.BEAM, around(low, a, 5, 0.05), around(low, a, WakingMaw.CONE_REACH, 0.05), 0.35, 0.35, color(DANGER, 1), color(DANGER, 1));
			}
		}
	}

	/** Where it will run. */
	public record Lane(Vec3 origin, Vec3 target) implements FxEffect {
		private static final double WIDE = 6;

		@Override
		public double duration() {
			return 1.5;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = target.subtract(origin).multiply(1, 0, 1);
			double far = way.length();
			Vec3 n = way.normalize();
			Vec3 side = n.cross(Y).scale(WIDE);
			Vec3 from = origin.add(0, LOW, 0);
			double fade = ramp(age, 0, 0.15) * (1 - ramp(age, 1.25, 1.5));
			for (int s = -1; s <= 1; s += 2) {
				c.beam(FxSurface.BEAM, from.add(side.scale(s)), from.add(way).add(side.scale(s)), 0.45, 0.45, color(DANGER, fade), color(DANGER, fade));
			}
			c.quad(FxSurface.FLOW, from.subtract(side), from.add(side), from.add(way).add(side), from.add(way).subtract(side), color(DANGER, 0.55 * fade), color(DANGER, 0.55 * fade));
			// Arrows that run faster as it winds up.
			int arrows = (int) (far / 5);
			for (int i = 0; i < arrows; i++) {
				double k = (i / (double) arrows + age * age * 0.5) % 1;
				Vec3 tip = from.add(n.scale(far * k)).add(0, 0.05, 0);
				for (int s = -1; s <= 1; s += 2) {
					c.beam(FxSurface.BEAM, tip, tip.subtract(n.scale(3)).add(side.scale(0.6 * s)), 0.35, 0.12, color(EMBER, fade), color(DANGER, 0.3 * fade));
				}
			}
		}
	}

	/** The ring to jump. It is exactly where the server says it is. */
	public record Wave(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return WakingMaw.WAVE_REACH / WakingMaw.WAVE_SPEED / 20;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.7, 160);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double r = 4 + age * 20 * WakingMaw.WAVE_SPEED;
			double fade = 1 - ramp(age, duration() - 0.35, duration());
			Vec3 low = origin.add(0, LOW, 0);
			c.band(FxSurface.BEAM, low, r - 0.7, 0, r + 0.5, 0, 72, 0, color(WHITE, fade), color(COLD, fade));
			c.band(FxSurface.FLOW, low, r - 0.4, 0, r + 0.4, 1.5, 72, age, color(DANGER, fade), color(VOID, 0));
			c.band(FxSurface.FLOW, low, r - 5, 0, r, 0.1, 72, -age, color(VOID, 0), color(VOID, 0.8 * fade));
			for (int i = 0; i < 60; i++) {
				double a = i * Math.TAU / 60 + rand(seed, i) * 0.1;
				c.shard(around(low, a, r, 0.2), new Vec3(Math.cos(a) * 0.5, 1, Math.sin(a) * 0.5), 0.7 + 0.6 * rand(seed, i + 70), 0.2, age * 3 + i, color(i % 3 == 0 ? WHITE : COLD, fade));
			}
		}
	}

	/** One tail, from its root to a point on the ground, drawn as far as k. */
	static void tail(FxCanvas c, Vec3 from, Vec3 to, double k, double alpha, int tint) {
		Vec3 top = from.lerp(to, 0.45).add(0, 15, 0);
		Vec3 last = from;
		int parts = 18;
		for (int i = 1; i <= parts; i++) {
			double t = i / (double) parts * k;
			Vec3 at = from.scale((1 - t) * (1 - t)).add(top.scale(2 * t * (1 - t))).add(to.scale(t * t));
			double wide = 1.35 - 0.9 * t;
			double seen = alpha * c.clear(at, 7);
			c.beam(FxSurface.FLOW, last, at, wide * 1.7, wide * 1.7, color(tint, 0.85 * seen), color(tint, 0.85 * seen));
			c.beam(FxSurface.BEAM, last, at, wide * 0.5, wide * 0.5, color(PALE, seen), color(PALE, seen));
			if (i % 3 == 0) {
				c.shard(at, at.subtract(last), 1.2 * wide, 0.5 * wide, i, color(COLD, 0.9 * seen));
			}
			last = at;
		}
		if (k >= 1) {
			c.shard(to.add(0, 1.4, 0), new Vec3(0, -1, 0), 2.2, 0.6, 0.4, color(WHITE, alpha * c.clear(to.add(0, 1.4, 0), 7)));
		}
	}

	public record Hook(Vec3 origin, Vec3 target, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 0.95;
		}

		@Override
		public void tick(double age, double before) {
			if (before < 0.2 && age >= 0.2) {
				ScreenShake.add(target, 0.4, 60);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.5, 0.95);
			tail(c, origin, target, Math.min(1, age / 0.2), fade, VOID);
			if (age > 0.2) {
				double t = age - 0.2;
				splinters(c, target, seed, 18, t, 7, 0.7, COLD, fade);
				wave(c, target, t * 2, 5, 1.6, VOID);
			}
		}
	}

	public record Cut(Vec3 origin, Vec3 root, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.8;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.9, 120);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.3, 1.8);
			Vec3 way = root.subtract(origin);
			Vec3 side = way.cross(Y).normalize();
			double drawn = 16 * outExpo(age * 5);
			c.beam(FxSurface.BEAM, origin.subtract(side.scale(drawn)).add(0, -2, 0), origin.add(side.scale(drawn)).add(0, 5, 0), 0.7 * fade, 0.7 * fade, color(WHITE, fade), color(WARM, fade));
			// The rest of the tail comes apart on its way up.
			for (int i = 0; i < 70; i++) {
				double k = rand(seed, i);
				double t = Math.max(0, age - k * 0.4);
				Vec3 at = origin.add(way.scale(k)).add(0, 15 * Math.sin(Math.PI * k) - 6 * t * t, 0).add(onSphere(seed, i).scale(5 * t));
				c.shard(at, onSphere(seed, i + 100).add(0, t, 0), 1.3 * fade, 0.4, t * 6 + i, color(i % 3 == 0 ? WARM : i % 3 == 1 ? PALE : VOID, fade));
			}
			c.sprite(FxSurface.GLOW, origin, 12 * outExpo(age * 3), color(WARM, 0.8 * fade));
		}
	}

	/** While it is down: gold on the ground, so everyone knows that now is the time. */
	public record Down(Vec3 origin, double seconds, long seed) implements FxEffect {
		@Override
		public double duration() {
			return seconds;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.8, 140);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double left = 1 - age / seconds;
			double fade = ramp(age, 0, 0.2) * ramp(left, 0, 0.1);
			Vec3 low = origin.add(0, LOW, 0);
			if (age < 1.6) {
				wave(c, origin, age, 22, 3, WARM);
			}
			c.disc(FxSurface.BROKEN_RING, low, new Vec3(Math.cos(age), 0, Math.sin(age)), new Vec3(-Math.sin(age), 0, Math.cos(age)), 14 / LINE, color(WARM, 0.9 * fade));
			c.band(FxSurface.BEAM, low, 14 * left - 0.2, 0, 14 * left + 0.2, 0, 48, 0, color(WHITE, fade), color(WARM, fade));
			for (int i = 0; i < 26; i++) {
				double rise = (age * 0.5 + rand(seed, i)) % 1;
				Vec3 at = around(low, rand(seed, i + 30) * Math.TAU + age * 0.3, 14 * Math.sqrt(rand(seed, i + 60)), rise * 11);
				c.beam(FxSurface.BEAM, at, at.add(0, 1.3, 0), 0.12, 0, color(WARM, fade * (1 - rise)), color(WARM, 0));
			}
		}
	}

	/** The roar that begins a phase. */
	public record Turn(Vec3 origin, int phase, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 3.4;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 1, 260);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			int tint = phase > 1 ? DANGER : VOID;
			double fade = 1 - ramp(age, 1.6, 3.4);
			wave(c, origin, age * 0.8, 52, 13, tint);
			c.beam(FxSurface.FLOW, origin, origin.add(0, 95 * outExpo(age), 0), 13 * fade, 5, color(tint, 0.8 * fade), color(tint, 0));
			c.beam(FxSurface.BEAM, origin, origin.add(0, 95 * outExpo(age), 0), 5 * fade, 2, color(PALE, fade), color(tint, 0));
			for (int i = 0; i < 7; i++) {
				double t = age - i * 0.13;
				if (t > 0) {
					double r = (10 + i * 3) * outExpo(t);
					double turn = age * (i % 2 == 0 ? 1.4 : -1) + i;
					c.disc(FxSurface.BROKEN_RING, origin.add(0, 4 + i * 6 * outExpo(t * 0.7), 0), new Vec3(Math.cos(turn), 0, Math.sin(turn)), new Vec3(-Math.sin(turn), 0, Math.cos(turn)), r / LINE, color(i % 2 == 0 ? tint : PALE, 0.9 * fade));
				}
			}
			splinters(c, origin.add(0, 8, 0), seed, 90, age, 42, 2.2, tint, fade);
		}
	}

	/** It breathes in, and the floor shows which way the breath will turn. */
	public record Inhale(Vec3 origin, double middle, double start, long seed) implements FxEffect {
		@Override
		public double duration() {
			return WakingMaw.BREATH_CHARGE / 20.0;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = age / duration();
			double arc = 2 * (middle - start);
			double fade = ramp(age, 0, 0.3);
			Vec3 low = origin.add(0, LOW, 0);
			int parts = 26;
			for (int i = 0; i < parts; i++) {
				Vec3 a = flat(start + arc * i / parts);
				Vec3 b = flat(start + arc * (i + 1) / parts);
				double lit = 0.25 + 0.75 * Math.max(0, 1 - 4 * Math.abs((age * 0.9) % 1 - i / (double) parts));
				c.quad(FxSurface.BEAM, low.add(a.scale(WakingMaw.BREATH_NEAR)), low.add(b.scale(WakingMaw.BREATH_NEAR)), low.add(b.scale(52)), low.add(a.scale(52)), color(DANGER, 0.55 * lit * fade), color(DANGER, 0.3 * lit * fade));
				c.beam(FxSurface.BEAM, low.add(a.scale(WakingMaw.BREATH_NEAR)), low.add(b.scale(WakingMaw.BREATH_NEAR)), 0.3, 0.3, color(COLD, fade), color(COLD, fade));
			}
			double facing = middle + (start - middle) * Math.clamp((age * 20 - WakingMaw.BREATH_CHARGE + 20) / 18, 0.0, 1.0);
			new Maw.Charge(origin.add(flat(facing).scale(15)).add(0, 13, 0), duration(), seed).draw(c, age);
			Vec3 first = flat(start);
			c.beam(FxSurface.BEAM, low.add(first.scale(WakingMaw.BREATH_NEAR)), low.add(first.scale(52)), 0.5 + k, 0.5 + k, color(WHITE, fade), color(DANGER, fade));
		}
	}

	/** The breath itself, dragged across the arena. */
	public record Fire(Vec3 origin, double from, double to, long seed) implements FxEffect {
		private static final double REACH = 54;

		@Override
		public double duration() {
			return WakingMaw.BREATH_TICKS / 20.0 + 0.9;
		}

		@Override
		public void tick(double age, double before) {
			if (age < WakingMaw.BREATH_TICKS / 20.0) {
				ScreenShake.add(origin.add(flat(yaw(age)).scale(26)), 0.13, 120);
			}
		}

		private double yaw(double age) {
			return from + (to - from) * Math.min(1, age * 20 / WakingMaw.BREATH_TICKS);
		}

		/** How far the breath gets before stone stops it. */
		private double reach(Vec3 dir) {
			Minecraft client = Minecraft.getInstance();
			Vec3 low = origin.add(dir.scale(WakingMaw.BREATH_NEAR)).add(0, 1.4, 0);
			HitResult hit = client.level.clip(new ClipContext(low, low.add(dir.scale(REACH - WakingMaw.BREATH_NEAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, client.player));
			return WakingMaw.BREATH_NEAR + hit.getLocation().distanceTo(low);
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double end = WakingMaw.BREATH_TICKS / 20.0;
			double width = (1 - ramp(age, end, end + 0.5)) * (1 + 0.12 * Math.sin(age * 70));
			// What it has already crossed goes on burning for a moment.
			for (int i = 0; i < 44; i++) {
				double when = i / 44.0 * end;
				double since = age - when;
				if (since > 0 && since < 0.95) {
					Vec3 dir = flat(yaw(when));
					double burn = 1 - since / 0.95;
					for (int j = 0; j < 5; j++) {
						double d = WakingMaw.BREATH_NEAR + 2 + (j + rand(seed, i * 5 + j)) * 8;
						c.sprite(FxSurface.PUFF, origin.add(dir.scale(d)).add(0, 0.7 + since * 3, 0), 2.2 + since * 1.6, color(j % 2 == 0 ? hue(VOID) : DANGER, 0.6 * burn));
					}
				}
			}
			if (width <= 0.01) {
				return;
			}
			Vec3 dir = flat(yaw(age));
			double far = reach(dir);
			Vec3 mouth = origin.add(dir.scale(15)).add(0, 13, 0);
			Vec3 near = origin.add(dir.scale(WakingMaw.BREATH_NEAR)).add(0, 0.3, 0);
			Vec3 hit = origin.add(dir.scale(far)).add(0, 1, 0);
			c.beam(FxSurface.BEAM, mouth, hit, 4.4 * width, 4 * width, color(hue(VOID), 0.8), color(DANGER, 0.7));
			c.beam(FxSurface.FLOW, mouth, hit, 2.8 * width, 2.6 * width, color(hue(COLD), 1), color(hue(PALE), 1));
			c.beam(FxSurface.BEAM, mouth, hit, 1.4 * width, 1.3 * width, color(WHITE, 1), color(WHITE, 1));
			Vec3 side = dir.cross(Y);
			for (int i = 0; i < 9; i++) {
				double k = (i / 9.0 + age * 1.8) % 1;
				Vec3 n = hit.subtract(mouth).normalize();
				c.disc(FxSurface.BROKEN_RING, mouth.lerp(hit, k), side, side.cross(n).normalize(), (3.5 + 2 * k) * width, color(i % 2 == 0 ? hue(PALE) : hue(VOID), 0.85));
			}
			// The curtain under it, which is what hurts.
			c.quad(FxSurface.FLOW, near, near.add(0, 9, 0), hit.add(0, 3.4, 0), hit.subtract(0, 0.7, 0), color(hue(VOID), 0.8 * width), color(DANGER, 0.8 * width));
			for (int i = 0; i < 22; i++) {
				double k = (i + rand(seed, i)) / 22;
				Vec3 at = near.lerp(hit.subtract(0, 0.7, 0), k);
				double lick = 2.5 + 2.5 * Math.sin(age * 23 + i * 2.1);
				c.beam(FxSurface.BEAM, at, at.add(0, 2 + lick, 0), 0.55 * width, 0.05, color(i % 3 == 0 ? DANGER : hue(COLD), 0.95), color(hue(VOID), 0));
			}
			c.sprite(FxSurface.GLOW, mouth, 11 * width, color(hue(PALE), 0.9));
			c.sprite(FxSurface.GLOW, hit, 8 * width, color(WARM, 0.9));
			c.sprite(FxSurface.PUFF, hit, 7 * width, color(hue(VOID), 0.8));
		}
	}

	/** A piece of the sky, and the place it is going to land. */
	public record Rain(Vec3 origin, double radius, double seconds, long seed) implements FxEffect {
		@Override
		public double duration() {
			return seconds + 0.9;
		}

		@Override
		public void tick(double age, double before) {
			if (before < seconds && age >= seconds) {
				ScreenShake.add(origin, 0.3, 40);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			if (age < seconds) {
				double k = age / seconds;
				circle(c, origin, radius, k, 0.9);
				Vec3 way = new Vec3(rand(seed, 1) - 0.5, 2.4, rand(seed, 2) - 0.5).normalize();
				Vec3 at = origin.add(way.scale(75 * (1 - k * k)));
				c.shard(at, way.scale(-1), 2.6, 0.9, age * 5, color(PALE, ramp(k, 0.1, 0.4)));
				c.beam(FxSurface.BEAM, at, at.add(way.scale(15)), 0.9, 0, color(COLD, ramp(k, 0.1, 0.4)), color(VOID, 0));
				c.sprite(FxSurface.GLOW, at, 3.4, color(COLD, 0.7 * k));
				return;
			}
			double t = age - seconds;
			double fade = 1 - t / 0.9;
			splinters(c, origin, seed, 22, t, 8, 0.8, COLD, fade);
			wave(c, origin, t * 2, radius * 1.7, 2, VOID);
			c.sprite(FxSurface.GLOW, origin.add(0, 1, 0), 5 * outExpo(t * 4), color(PALE, fade));
		}
	}

	public record Shatter(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.9;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.75, 90);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.4, 1.9);
			for (int i = 0; i < 5; i++) {
				splinters(c, origin.add(0, 1 + i * 2.8, 0), seed + i, 24, age, 11, 1.5, i % 2 == 0 ? COLD : VOID, fade);
				c.sprite(FxSurface.PUFF, origin.add(0, 1 + i * 2.6, 0), 4 + age * 5, color(COLD, 0.5 * fade));
			}
			wave(c, origin, age, 14, 3, COLD);
		}
	}

	public record Heart(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.5;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.6, 90);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.2, 1.5);
			c.sprite(FxSurface.GLOW, origin, 13 * outExpo(age * 3), color(DANGER, fade));
			c.beam(FxSurface.BEAM, origin, origin.add(0, 70 * outExpo(age * 2), 0), 1.6 * fade, 0.2, color(WHITE, fade), color(DANGER, 0));
			splinters(c, origin, seed, 60, age, 17, 1.2, DANGER, fade);
			for (int i = 0; i < 3; i++) {
				c.sprite(FxSurface.BROKEN_RING, origin, (4 + 6 * i) * outExpo(age * 2), color(i == 1 ? WHITE : DANGER, fade));
			}
		}
	}

	/** The hole that is left when all light is drawn to its edge. */
	private static void eclipse(FxCanvas c, Vec3 at, double r, double age, long seed, double alpha) {
		c.halo(at, r * 4.6, r * 1.3, color(DANGER, 0.75 * alpha));
		c.halo(at, r * 2.6, r * 1.2, color(EMBER, 0.6 * alpha));
		for (int i = 0; i < 3; i++) {
			c.sprite(FxSurface.BROKEN_RING, at, r / LINE * (1 + 0.06 * i + 0.02 * Math.sin(age * 5 + i)) / 0.94, color(i == 0 ? WHITE : i == 1 ? EMBER : DANGER, alpha));
		}
		for (int i = 0; i < 4; i++) {
			double turn = age * (0.8 + 0.3 * i) * (i % 2 == 0 ? 1 : -1) + i;
			Vec3 a = new Vec3(Math.cos(turn), 0.35 * Math.sin(i * 1.7), Math.sin(turn)).normalize();
			c.disc(FxSurface.BROKEN_RING, at, a, a.cross(new Vec3(0.2 * i, 1, 0.3)).normalize(), r * (1.55 + 0.35 * i) / LINE, color(i % 2 == 0 ? DANGER : PALE, 0.8 * alpha));
		}
		for (int i = 0; i < 56; i++) {
			Vec3 n = onSphere(seed, i);
			double reach = r * (1.35 + 0.5 * Math.sin(age * (3 + rand(seed, i) * 4) + i));
			c.beam(FxSurface.BEAM, at.add(n.scale(r * 1.02)), at.add(n.scale(reach)), 0.35 + r * 0.04, 0, color(EMBER, 0.75 * alpha), color(DANGER, 0));
		}
	}

	public record Sun(Vec3 origin, double seconds, long seed) implements FxEffect {
		@Override
		public double duration() {
			return seconds;
		}

		@Override
		public void tick(double age, double before) {
			ScreenShake.add(origin, 0.05 + 0.05 * age / seconds, 160);
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = age / seconds;
			double r = 2 + 9 * Math.sqrt(k);
			eclipse(c, origin, r, age, seed, ramp(age, 0, 1));
			// Everything loose in here drifts up into it.
			for (int i = 0; i < 90; i++) {
				double life = (age * (0.12 + 0.1 * rand(seed, i)) + rand(seed, i + 100)) % 1;
				double a = rand(seed, i + 200) * Math.TAU + age * 0.5 + life * 3;
				double far = (8 + 34 * rand(seed, i + 300)) * (1 - life);
				Vec3 at = around(origin, a, far + r * life, -WakingMaw.SUN_HEIGHT * Math.pow(1 - life, 1.5));
				c.shard(at, new Vec3(-Math.sin(a), 0.8, Math.cos(a)), 0.5 + 0.7 * rand(seed, i + 400), 0.25, age * 2 + i, color(i % 3 == 0 ? EMBER : i % 3 == 1 ? DANGER : PALE, 0.9 * Math.sin(life * Math.PI)));
			}
			// How long is left, written on the floor.
			Vec3 low = origin.subtract(0, WakingMaw.SUN_HEIGHT - LOW, 0);
			double ring = 44 * (1 - k);
			c.band(FxSurface.BEAM, low, ring - 0.4, 0, ring + 0.4, 0, 80, 0, color(DANGER, 0.95), color(EMBER, 0.95));
		}
	}

	/** The sun drops on the one who made it. */
	public record SunFalls(Vec3 origin, Vec3 target, long seed) implements FxEffect {
		private static final double DROP = 0.6;

		@Override
		public double duration() {
			return 4;
		}

		@Override
		public void tick(double age, double before) {
			if (before < DROP && age >= DROP) {
				ScreenShake.add(target, 1, 300);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			if (age < DROP) {
				double k = age / DROP;
				eclipse(c, origin.lerp(target.add(0, 9, 0), k * k), 8 - 3 * k, age * 3, seed, 1);
				return;
			}
			new Maw.Blast(target.add(0, 9, 0), seed).draw(c, age - DROP);
			wave(c, target, age - DROP, 44, 10, WARM);
		}
	}

	/** Nobody stopped it. */
	public record SunBursts(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 3.2;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 1, 400);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double r = 66 * outExpo(age * 1.1);
			double fade = 1 - ramp(age, 0.5, 2.6);
			c.ball(FxSurface.FLOW, origin, r, 14, 40, age, color(DANGER, 0.7 * fade), color(EMBER, 0.8 * fade));
			c.sprite(FxSurface.GLOW, origin.add(0, 12, 0), 60 * outExpo(age * 2), color(WHITE, Math.max(0, 0.9 - age)));
			for (int i = 0; i < 4; i++) {
				wave(c, origin, age - i * 0.2, 56, 12 - i * 2, i % 2 == 0 ? DANGER : EMBER);
			}
			for (int i = 0; i < 70; i++) {
				double a = i * Math.TAU / 70 + rand(seed, i) * 0.1;
				Vec3 at = around(origin, a, r * (0.5 + 0.5 * rand(seed, i + 80)), 0.4);
				c.beam(FxSurface.BEAM, at, at.add(0, 7 + 12 * rand(seed, i + 160), 0), 0.8 * fade, 0, color(i % 2 == 0 ? EMBER : DANGER, fade), color(VOID, 0));
			}
			splinters(c, origin.add(0, 4, 0), seed, 110, age, 50, 2.4, EMBER, fade);
		}
	}

	/** Chains out of the dark on every side, and at the end one long column of light. */
	public record End(Vec3 origin, Vec3 start, long seed) implements FxEffect {
		private static final double SHUT = WakingMaw.ENDS / 20.0;
		private static final int CHAINS = 18;

		@Override
		public double duration() {
			return SHUT + 6;
		}

		@Override
		public void tick(double age, double before) {
			if (age < SHUT) {
				ScreenShake.add(origin, 0.05 + 0.025 * age, 200);
			} else if (before < SHUT) {
				ScreenShake.add(origin, 1, 300);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			if (age < SHUT) {
				Vec3 beast = start;
				double size = 1;
				float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
				for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
					if (entity instanceof WakingMaw maw) {
						beast = maw.getPosition(partial);
						size = maw.size(partial);
					}
				}
				Vec3 heart = beast.add(0, 12 * size, 0);
				double drawn = outExpo(age * 1.3);
				double pull = 1 - ramp(age, 1.5, 3);
				for (int i = 0; i < CHAINS; i++) {
					Vec3 from = around(origin, i * Math.TAU / CHAINS, 56, 8 + 26 * rand(seed, i));
					Vec3 hold = heart.add(onSphere(seed, i).scale(8 * size));
					Vec3 last = from;
					for (int j = 1; j <= 20; j++) {
						double k = j / 20.0 * drawn;
						Vec3 at = from.lerp(hold, k).add(0, Math.sin(Math.PI * k) * (5 * pull + 0.4) * Math.sin(i * 1.9 + age * 3), 0);
						c.beam(FxSurface.BEAM, last, at, 0.45, 0.45, color(WARM, 0.95), color(WHITE, 0.95));
						if (j % 2 == 0) {
							Vec3 way = at.subtract(last).normalize();
							Vec3 side = way.cross(Y.add(0.01, 0, 0)).normalize();
							c.disc(FxSurface.BROKEN_RING, at, side, side.cross(way), 1.3, color(WARM, 0.9));
						}
						last = at;
					}
				}
				for (int i = 0; i < 5; i++) {
					double r = 14 * size * drawn;
					c.band(FxSurface.FLOW, heart.add(0, (i * 5 - 10) * size, 0), r, 0, r, 1.4, 40, age * (2.4 + i), color(WARM, 0.9), color(PALE, 0.7));
				}
				c.sprite(FxSurface.GLOW, heart, 12 + 26 * ramp(age, 2.5, SHUT), color(WARM, 0.4 + 0.5 * ramp(age, 2.5, SHUT)));
				return;
			}
			double t = age - SHUT;
			double fade = 1 - ramp(t, 3.2, 6);
			Vec3 at = origin.add(0, 7, 0);
			c.beam(FxSurface.BEAM, origin, origin.add(0, 160 * outExpo(t), 0), 9 * fade, 4, color(PALE, 0.9 * fade), color(WARM, 0));
			c.beam(FxSurface.FLOW, origin, origin.add(0, 130 * outExpo(t), 0), 5 * fade, 2, color(WARM, fade), color(PALE, 0));
			c.sprite(FxSurface.GLOW, at, 70 * outExpo(t * 2), color(WHITE, Math.max(0, 1 - t)));
			for (int i = 0; i < 4; i++) {
				if (t > i * 0.4) {
					wave(c, origin, (t - i * 0.4) * 0.7, 52, 9 - i, i % 2 == 0 ? WARM : COLD);
				}
			}
			splinters(c, at, seed, 120, t, 46, 2, WARM, Math.max(0, 1 - t / 2));
			for (int i = 0; i < 170; i++) {
				double fall = t - 2.2 * rand(seed, i + 700);
				if (fall > 0) {
					double a = rand(seed, i) * Math.TAU + fall * 0.25;
					Vec3 petal = around(origin, a, 44 * Math.sqrt(rand(seed, i + 200)) * Math.min(1, fall), 30 - fall * (6 + 3 * rand(seed, i + 500)));
					Vec3 way = new Vec3(Math.cos(fall * 3 + i), -0.5, Math.sin(fall * 3 + i)).normalize();
					c.feather(petal, way, way.cross(Y).normalize(), 1.1, 0.5, color(i % 3 == 0 ? 0xFFB9DE : WARM, fade), color(PALE, fade));
				}
			}
		}
	}

	/** The way in and the way out. */
	public record Door(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.9;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double open = outExpo(age * 1.3);
			double fade = 1 - ramp(age, 1.3, 1.9);
			Vec3 low = origin.add(0, 0.1, 0);
			for (int i = 0; i < 3; i++) {
				double turn = age * (2 + i) * (i % 2 == 0 ? 1 : -1);
				c.disc(FxSurface.BROKEN_RING, low.add(0, i * 0.9 * open, 0), new Vec3(Math.cos(turn), 0, Math.sin(turn)), new Vec3(-Math.sin(turn), 0, Math.cos(turn)), (3 - i * 0.6) * open, color(i == 1 ? VOID : PALE, fade));
			}
			c.band(FxSurface.FLOW, low, 1.6 * open, 0, 0.7, 14 * open, 28, age * 3, color(COLD, 0.9 * fade), color(VOID, 0));
			c.beam(FxSurface.BEAM, low, low.add(0, 60 * open, 0), 0.9 * fade, 0.5, color(PALE, 0.8 * fade), color(VOID, 0));
			for (int i = 0; i < 26; i++) {
				double k = (age * 0.9 + rand(seed, i)) % 1;
				c.shard(around(low, i * 2.4 + age * 3, 2.2 * (1 - k * 0.6), k * 7), Y, 0.4, 0.12, age * 5, color(i % 2 == 0 ? PALE : COLD, fade * (1 - k)));
			}
		}
	}

	/** The technique it leaves behind. It follows the eyes of whoever cast it. */
	public record Breath(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		private static final double OPENS = 0.9;
		private static final double SHUTS = 2.6;

		@Override
		public double duration() {
			return 3.1;
		}

		@Override
		public void tick(double age, double before) {
			if (before < OPENS && age >= OPENS) {
				ScreenShake.add(origin, 0.6, 60);
			} else if (age > OPENS && age < SHUTS) {
				ScreenShake.add(origin, 0.06, 60);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Minecraft client = Minecraft.getInstance();
			float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			Vec3 eye = origin;
			Vec3 way = look;
			Entity caster = client.player;
			double nearest = 36;
			for (Player player : client.level.players()) {
				double far = player.getEyePosition(partial).distanceToSqr(origin);
				if (far < nearest) {
					nearest = far;
					caster = player;
					eye = player.getEyePosition(partial);
					way = player.getViewVector(partial);
				}
			}
			boolean own = caster == client.player && client.options.getCameraType().isFirstPerson();
			Vec3 side = way.cross(Y).lengthSqr() < 0.001 ? X : way.cross(Y).normalize();
			Vec3 up = side.cross(way);
			Vec3 mouth = eye.add(way.scale(own ? 2.6 : 1.6)).subtract(up.scale(own ? 0.9 : 0.2));
			if (age < OPENS) {
				double k = age / OPENS;
				for (int i = 0; i < 50; i++) {
					double life = (age * (1.2 + rand(seed, i)) + rand(seed, i + 60)) % 1;
					Vec3 n = onSphere(seed, i);
					Vec3 at = mouth.add(n.scale(5 * Math.pow(1 - life, 1.6)));
					c.beam(FxSurface.BEAM, at, at.add(n.scale(0.7)), 0.05, 0, color(i % 4 == 0 ? WARM : COLD, life * k), color(VOID, 0));
				}
				double size = 0.12 + 0.5 * k * k;
				c.ball(FxSurface.FLOW, mouth, size * 1.3, 10, 18, age * 8, color(VOID, 0.9), color(COLD, 0.9));
				c.sprite(FxSurface.GLOW, mouth, size * 4, color(VOID, 0.8 * k));
				for (int i = 0; i < 3; i++) {
					double turn = age * (5 + i) + i * 2;
					c.disc(FxSurface.BROKEN_RING, mouth, side.scale(Math.cos(turn)).add(up.scale(Math.sin(turn))), side.scale(-Math.sin(turn)).add(up.scale(Math.cos(turn))), 0.7 + i * 0.45 * k, color(i == 1 ? VOID : PALE, k));
				}
				return;
			}
			double width = ramp(age, OPENS, OPENS + 0.12) * (1 - ramp(age, SHUTS, 3.1)) * (1 + 0.12 * Math.sin(age * 70));
			Vec3 hit = client.level.clip(new ClipContext(eye, eye.add(way.scale(44)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
			c.beam(FxSurface.BEAM, mouth, hit, 1.1 * width, 2.4 * width, color(VOID, 0.8), color(VOID, 0.7));
			c.beam(FxSurface.FLOW, mouth, hit, 0.7 * width, 1.6 * width, color(COLD, 1), color(PALE, 1));
			c.beam(FxSurface.BEAM, mouth, hit, 0.3 * width, 0.8 * width, color(WHITE, 1), color(WHITE, 1));
			for (int i = 0; i < 9; i++) {
				double k = (i / 9.0 + age * 2) % 1;
				c.disc(FxSurface.BROKEN_RING, mouth.lerp(hit, k), side, up, (0.9 + 2.4 * k) * width, color(i % 2 == 0 ? PALE : VOID, 0.85));
			}
			c.sprite(FxSurface.GLOW, hit, 5 * width, color(PALE, 0.9));
			c.sprite(FxSurface.PUFF, hit, 4 * width, color(VOID, 0.8));
			splinters(c, hit, seed + (long) (age * 5), 14, (age * 5) % 1 * 0.5, 9, 0.6, WARM, width);
		}
	}

	// Things that stay as long as what they belong to does

	static void limb(FxCanvas c, Vec3 at, boolean heart, Vec3 root, int phase, double time, int id) {
		if (!heart) {
			if (root != null) {
				tail(c, root, at.add(0, 5.2, 0), 1, 0.9, phase == 3 ? DANGER : VOID);
			}
			c.disc(FxSurface.BROKEN_RING, at.add(0, LOW, 0), X, Z, 3.4 + 0.3 * Math.sin(time * 6), color(WARM, 0.95));
			c.sprite(FxSurface.GLOW, at.add(0, 2, 0), 4.5, color(WARM, 0.45 + 0.2 * Math.sin(time * 6)));
			c.beam(FxSurface.BEAM, at, at.add(0, 26, 0), 0.35, 0, color(WARM, 0.8), color(WARM, 0));
			return;
		}
		double beat = Math.pow(Math.max(0, Math.sin(time * 5 + id)), 6);
		Vec3 core = at.add(0, 2, 0);
		c.sprite(FxSurface.GLOW, core, 5 + 2 * beat, color(DANGER, 0.8));
		for (int i = 0; i < 9; i++) {
			double a = i * Math.TAU / 9 + time * 0.8;
			c.shard(core.add(Math.cos(a) * (1 + 0.25 * beat), 0.5 * Math.sin(i * 2.2), Math.sin(a) * (1 + 0.25 * beat)), new Vec3(Math.cos(a), 0.9 * Math.sin(i * 1.3), Math.sin(a)), 1.1 + 0.4 * beat, 0.45, i, color(i % 2 == 0 ? DANGER : EMBER, 1));
		}
		c.shard(core, Y, 1.8 + 0.4 * beat, 0.8, time, color(WHITE, 0.95));
		c.disc(FxSurface.BROKEN_RING, at.add(0, LOW, 0), new Vec3(Math.cos(time), 0, Math.sin(time)), new Vec3(-Math.sin(time), 0, Math.cos(time)), 4.4, color(DANGER, 0.95));
		Vec3 sun = new Vec3(0.5, InnerMoon.FLOOR + WakingMaw.SUN_HEIGHT, 0.5);
		c.beam(FxSurface.FLOW, core, sun, 0.8, 1.6, color(DANGER, 0.9), color(EMBER, 0.9));
		c.beam(FxSurface.BEAM, core, sun, 0.25, 0.5, color(WHITE, 0.9), color(WHITE, 0.9));
		for (int i = 0; i < 6; i++) {
			double k = (time * 0.6 + i / 6.0) % 1;
			c.sprite(FxSurface.GLOW, core.lerp(sun, k), 1.8, color(EMBER, 0.9));
		}
	}

	/** The sky in here: rings that were the moon's bones, a crack with light behind it, and dust that never settled. */
	public static void sky(FxCanvas c, double time, int phase) {
		int tint = phase == 3 ? DANGER : VOID;
		int soft = phase == 3 ? EMBER : COLD;
		Vec3 at = new Vec3(0.5, InnerMoon.FLOOR, 0.5);
		for (int i = 0; i < 4; i++) {
			double turn = time * (0.02 + 0.008 * i) * (i % 2 == 0 ? 1 : -1) + i * 1.3;
			double tilt = 0.25 + 0.22 * i;
			Vec3 a = new Vec3(Math.cos(turn), Math.sin(turn) * tilt, Math.sin(turn)).normalize();
			Vec3 b = new Vec3(-Math.sin(turn), Math.cos(turn) * tilt * 0.6, Math.cos(turn)).normalize();
			c.disc(FxSurface.BROKEN_RING, at.add(0, 6 + 5 * i, 0), a, b, 95 + i * 22, color(i % 2 == 0 ? PALE : tint, 0.7));
		}
		for (int i = 0; i < 9; i++) {
			double a = i * Math.TAU / 9 + 0.4;
			c.sprite(FxSurface.PUFF, around(at, a + time * 0.003, 120, 24 + 30 * Math.sin(i * 2.1)), 52, color(i % 2 == 0 ? tint : 0x2A3FA8, 0.28));
		}
		// The crack overhead.
		Vec3 last = around(at, 1.1, 74, 88);
		for (int i = 1; i <= 14; i++) {
			double k = i / 14.0;
			Vec3 next = around(at, 1.1, 74 - 148 * k, 88 + 9 * Math.sin(Math.PI * k) + 5 * (rand(11, i) - 0.5)).add(-14 * (rand(12, i) - 0.5), 0, 14 * (rand(13, i) - 0.5));
			double wide = 2.6 * Math.sin(Math.PI * Math.min(0.97, k));
			c.beam(FxSurface.BEAM, last, next, wide + 0.4, wide + 0.4, color(soft, 0.9), color(soft, 0.9));
			c.beam(FxSurface.FLOW, last, next, wide * 4, wide * 4, color(tint, 0.5), color(tint, 0.5));
			last = next;
		}
		for (int i = 0; i < 90; i++) {
			double a = rand(3, i) * Math.TAU + time * (0.01 + 0.02 * rand(4, i));
			double far = 50 + 60 * rand(5, i);
			double y = -20 + 75 * rand(6, i) + 2 * Math.sin(time * 0.4 + i);
			c.shard(around(at, a, far, y), onSphere(7, i), 0.8 + 2.4 * rand(8, i), 0.6, time * 0.4 + i, color(i % 4 == 0 ? tint : PALE, 0.75));
		}
		for (int i = 0; i < 70; i++) {
			double rise = (time * 0.05 + rand(21, i)) % 1;
			Vec3 mote = around(at, rand(22, i) * Math.TAU + time * 0.05, 44 * Math.sqrt(rand(23, i)), rise * 24);
			c.beam(FxSurface.BEAM, mote, mote.add(0, 0.35, 0), 0.05, 0.01, color(soft, 0.8 * Math.sin(rise * Math.PI)), color(PALE, 0));
		}
	}
}
