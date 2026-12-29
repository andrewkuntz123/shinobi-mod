package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Nagihane. Every part of her is feathers and moonlight; only the eyes are gold. */
public final class Owl {
	static final int SNOW = 0xE6F0FF;
	static final int DUSK = 0x6C7BD8;
	static final int DEEP = 0x2E3C9E;
	static final int GOLD = 0xFFC94A;
	static final int BLOOD = 0xFF3B4E;
	private static final Vec3 UP = new Vec3(0, 1, 0);

	private Owl() {
	}

	/** One wing: three rows of feathers fanned along a bent arm. Lift runs from -1, swept down, to 1, raised. */
	static void wing(FxCanvas c, Vec3 shoulder, Vec3 facing, Vec3 out, double span, double lift, double spread, double alpha) {
		double rise = lift * 0.75;
		Vec3 elbow = shoulder.add(out.scale(span * 0.34 * spread)).add(0, span * (0.12 + 0.2 * rise), 0).subtract(facing.scale(span * 0.08));
		Vec3 wrist = elbow.add(out.scale(span * 0.36 * spread)).add(0, span * (0.08 + 0.3 * rise), 0).add(facing.scale(span * 0.05));
		c.beam(FxSurface.BEAM, shoulder, elbow, 0.16, 0.13, color(SNOW, alpha), color(SNOW, alpha));
		c.beam(FxSurface.BEAM, elbow, wrist, 0.13, 0.07, color(SNOW, alpha), color(SNOW, alpha));
		int count = 19;
		for (int row = 0; row < 3; row++) {
			for (int i = 0; i < count; i++) {
				double k = i / (count - 1.0);
				Vec3 root = k < 0.45 ? shoulder.lerp(elbow, k / 0.45) : elbow.lerp(wrist, (k - 0.45) / 0.55);
				double fan = Math.pow(k, 1.6);
				// Inner feathers hang, outer ones reach past the wrist.
				Vec3 way = out.scale(0.12 + 1.25 * fan * spread).add(0, -1 + fan * (0.95 + 0.9 * rise), 0).subtract(facing.scale(0.28 - 0.1 * fan)).normalize();
				double length = span * (0.33 + 0.3 * Math.sin(Math.PI * Math.min(1, 0.3 + k * 0.62))) * (1 - row * 0.3);
				Vec3 flat = way.cross(facing).normalize();
				c.feather(root.add(facing.scale(row * 0.05)), way, flat, length, span * (0.085 - row * 0.012),
					color(row == 0 ? DUSK : SNOW, alpha * (row == 0 ? 0.85 : 0.6)), color(row == 0 ? DEEP : DUSK, alpha * 0.8));
			}
		}
	}

	/** The whole owl, standing around whoever carries her. Size 1 is about seven blocks tall. */
	static void draw(FxCanvas c, Vec3 feet, Vec3 facing, double time, double size, double flap, double spread, double alpha, boolean wild) {
		Vec3 out = facing.cross(UP).normalize();
		double breath = 1 + 0.02 * Math.sin(time * 2.2);
		Vec3 base = feet.subtract(facing.scale(0.5 * size));
		int eye = wild ? BLOOD : GOLD;

		// Body: rows of breast feathers wrapped around a barrel.
		c.sprite(FxSurface.GLOW, base.add(0, 2.6 * size, 0), 4.4 * size, color(DEEP, alpha * 0.55));
		for (int row = 0; row < 7; row++) {
			double h = (1.2 + row * 0.56) * size;
			double r = (0.75 + 0.75 * Math.sin(Math.PI * (0.18 + row / 7.0 * 0.72))) * size * breath;
			int around = 13;
			for (int i = 0; i < around; i++) {
				double a = (i + (row % 2) * 0.5) * Math.TAU / around;
				Vec3 n = facing.scale(Math.cos(a)).add(out.scale(Math.sin(a)));
				Vec3 side = n.cross(UP);
				c.feather(base.add(n.scale(r)).add(0, h, 0), new Vec3(n.x * 0.22, -1, n.z * 0.22).normalize(), side, 1.15 * size, 0.62 * size,
					color(row % 2 == 0 ? SNOW : DUSK, alpha * 0.55), color(DUSK, alpha * 0.45));
			}
		}
		for (int i = -3; i <= 3; i++) {
			Vec3 way = facing.scale(-0.75).add(out.scale(i * 0.17)).add(0, -0.55, 0).normalize();
			c.feather(base.add(0, 1.5 * size, 0).subtract(facing.scale(0.7 * size)), way, way.cross(UP).normalize(), 2.3 * size, 0.42 * size, color(DUSK, alpha * 0.9), color(DEEP, alpha));
		}
		for (int s = -1; s <= 1; s += 2) {
			// Feet, with three talons each.
			Vec3 foot = feet.add(out.scale(0.62 * s * size)).add(facing.scale(0.25 * size)).add(0, 0.12, 0);
			c.beam(FxSurface.BEAM, foot.add(0, 1.1 * size, 0), foot, 0.12 * size, 0.1 * size, color(SNOW, alpha), color(GOLD, alpha));
			for (int t = -1; t <= 1; t++) {
				c.shard(foot.add(facing.scale(0.22 * size)).add(out.scale(t * 0.17 * size)), facing.add(out.scale(t * 0.5)).add(0, -0.25, 0), 0.42 * size, 0.07 * size, 0, color(GOLD, alpha));
			}
			wing(c, base.add(out.scale(0.95 * s * size)).add(0, 4.5 * size, 0), facing, out.scale(s), 6.4 * size, flap, spread, alpha);
		}

		// Head: two round face discs, brow tufts, a small beak, and the eyes.
		double tilt = 0.12 * Math.sin(time * 0.9);
		Vec3 up = UP.add(out.scale(tilt)).normalize();
		Vec3 right = facing.cross(up).normalize();
		Vec3 head = base.add(0, 5.55 * size, 0).add(facing.scale(0.35 * size));
		c.sprite(FxSurface.GLOW, head, 2.0 * size, color(SNOW, alpha * 0.5));
		for (int i = 0; i < 26; i++) {
			double a = i * Math.TAU / 26;
			Vec3 n = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
			c.feather(head.add(n.scale(0.5 * size)), n, n.cross(facing), 0.85 * size, 0.34 * size, color(SNOW, alpha * 0.75), color(DUSK, alpha * 0.8));
		}
		boolean seen = c.faces(head, facing);
		if (!seen) {
			// From behind she is only the back of a head: overlapping rows, no eyes.
			for (int i = 0; i < 24; i++) {
				double a = i * 2.4;
				double r = 0.16 * Math.sqrt(i) * size;
				c.feather(head.subtract(facing.scale(0.4 * size)).add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r + 0.3 * size)), up.scale(-1), right, 0.75 * size, 0.42 * size, color(SNOW, alpha * 0.55), color(DUSK, alpha * 0.5));
			}
		}
		Vec3 face = head.add(facing.scale(0.5 * size));
		for (int s = -1; s <= 1; s += 2) {
			Vec3 at = face.add(right.scale(0.48 * s * size)).add(up.scale(0.08 * size));
			for (int i = 0; i < 16 && seen; i++) {
				double a = i * Math.TAU / 16 + time * 0.1 * s;
				Vec3 n = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
				c.feather(at.add(n.scale(0.2 * size)), n, n.cross(facing), 0.42 * size, 0.17 * size, color(SNOW, alpha * 0.8), color(DUSK, alpha * 0.6));
			}
			double blink = Math.sin(time * 0.7) > 0.985 ? 0.12 : 1;
			if (seen) {
				c.sprite(FxSurface.GLOW, at.add(facing.scale(0.1 * size)), 0.85 * size, color(eye, alpha * 0.8));
				c.disc(FxSurface.GLOW, at.add(facing.scale(0.14 * size)), right, up.scale(blink), 0.44 * size, color(eye, alpha));
				c.disc(FxSurface.BROKEN_RING, at.add(facing.scale(0.16 * size)), right, up.scale(blink), 0.36 * size, color(eye, alpha));
			}
			for (int t = 0; t < 4; t++) {
				Vec3 tuft = up.scale(1 - t * 0.16).add(right.scale(s * (0.42 + t * 0.2))).normalize();
				c.feather(head.add(right.scale(0.5 * s * size)).add(up.scale(0.62 * size)), tuft, tuft.cross(facing), (1.35 - t * 0.2) * size, 0.24 * size, color(SNOW, alpha), color(DUSK, alpha));
			}
		}
		if (seen) {
			c.shard(face.add(up.scale(-0.22 * size)).add(facing.scale(0.12 * size)), up.scale(-1).add(facing.scale(0.35)), 0.36 * size, 0.13 * size, 0.78, color(GOLD, alpha));
		}

		// A thin moon hangs behind her, and loose down drifts off.
		Vec3 halo = head.subtract(facing.scale(1.6 * size));
		c.disc(FxSurface.BROKEN_RING, halo, right, up, 3.4 * size, color(wild ? BLOOD : SNOW, alpha * 0.8));
		for (int i = 0; i < 22; i++) {
			double life = (time * 0.24 + rand(77, i)) % 1;
			double a = rand(77, i + 40) * Math.TAU + life * 2.4;
			double r = (1.6 + rand(77, i + 80) * 3.4) * size;
			Vec3 at = feet.add(Math.cos(a) * r, (6.2 - life * 6) * size, Math.sin(a) * r);
			Vec3 sway = new Vec3(Math.cos(time * 2 + i), -0.5, Math.sin(time * 2 + i)).normalize();
			c.feather(at, sway, sway.cross(UP).normalize(), 0.55, 0.16, color(SNOW, alpha * Math.sin(life * Math.PI)), color(DUSK, alpha * Math.sin(life * Math.PI)));
		}
	}

	/** The first crack: a mantle of feathers on the shoulders, folded ghost wings, and her eyes over yours. */
	static void mantle(FxCanvas c, Vec3 feet, Vec3 facing, double time, double strength) {
		Vec3 out = facing.cross(UP).normalize();
		double alpha = 0.55 + 0.35 * strength;
		Vec3 neck = feet.add(0, 1.42, 0);
		for (int row = 0; row < 3; row++) {
			for (int i = 0; i < 15; i++) {
				double a = (i + row * 0.5) * Math.TAU / 15;
				Vec3 n = facing.scale(Math.cos(a)).add(out.scale(Math.sin(a)));
				if (n.dot(facing) > 0.75) {
					continue;
				}
				double sway = 0.12 * Math.sin(time * 5 + i * 1.3 + row);
				Vec3 way = new Vec3(n.x * (0.42 + sway), -1, n.z * (0.42 + sway)).normalize();
				c.feather(neck.add(n.scale(0.2 + row * 0.05)).add(0, 0.1 - row * 0.2, 0), way, n.cross(UP), 0.72 + row * 0.22, 0.26, color(row == 0 ? SNOW : DUSK, alpha), color(DEEP, alpha * 0.7));
			}
		}
		double open = 0.32 + 0.3 * strength;
		for (int s = -1; s <= 1; s += 2) {
			wing(c, neck.add(out.scale(0.24 * s)).subtract(facing.scale(0.2)), facing, out.scale(s), 1.9 + 0.8 * strength, 0.2 + 0.25 * Math.sin(time * 2.4), open, alpha * 0.7);
			Vec3 eye = feet.add(0, 2.55, 0).subtract(facing.scale(0.35)).add(out.scale(0.24 * s));
			c.sprite(FxSurface.GLOW, eye, 0.26, color(GOLD, strength));
			c.disc(FxSurface.BROKEN_RING, eye, out, UP, 0.19, color(GOLD, strength));
		}
		for (int i = 0; i < 12; i++) {
			double life = (time * 0.9 + i / 12.0) % 1;
			double a = i * 2.4 + time;
			Vec3 at = feet.add(Math.cos(a) * 0.75, life * 2.4, Math.sin(a) * 0.75);
			c.feather(at, new Vec3(0, 1, 0), new Vec3(-Math.sin(a), 0, Math.cos(a)), 0.4, 0.11, color(SNOW, alpha * (1 - life)), color(DUSK, 0));
		}
	}
}
