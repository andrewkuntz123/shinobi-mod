package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Basalt slabs burst up in a ring, hum with amber seams, then fly apart. */
public record BasaltCrown(Vec3 origin, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final int AMBER = 0xFFB347;
	private static final int BASALT = 0x9A5A22;
	private static final int SLABS = 11;

	@Override
	public double duration() {
		return 4.2;
	}

	@Override
	public void tick(double age, double before) {
		if (before == 0) {
			ScreenShake.add(origin, 0.4, 26);
		}
		if (before < 3 && age >= 3) {
			ScreenShake.add(origin, 0.8, 40);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 ground = origin.add(0, 0.07, 0);
		double out = Math.max(0, age - 3);
		double fade = 1 - ramp(age, 3.3, 4.2);
		double pulse = 0.75 + 0.25 * Math.sin(age * 8) + ramp(age, 2.4, 3) * 0.4;
		c.disc(FxSurface.BROKEN_RING, ground, X, Z, 3.6 + outExpo(out * 2) * 6, color(AMBER, fade * pulse));
		c.disc(FxSurface.GLOW, ground, X, Z, 4.4, color(BASALT, fade * 0.8));
		for (int i = 0; i < SLABS; i++) {
			double a = i * Math.TAU / SLABS + age * 0.15 + out * 0.6;
			double rise = outExpo((age - i * 0.025) * 3);
			Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
			Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a));
			double r = 3.2 + outExpo(out * 1.6) * 7.5;
			double tall = 2.3 + rand(seed, i) * 1.2;
			Vec3 base = ground.add(way.scale(r)).add(0, (rise - 1) * tall + out * 1.6 - out * out * 1.8, 0);
			slab(c, base, side.scale(0.62), way, new Vec3(way.x * (0.28 + out), 1, way.z * (0.28 + out)).normalize().scale(tall), fade, pulse, seed + i);
		}
		if (out > 0) {
			c.band(FxSurface.FLOW, ground, 3 + 7 * outExpo(out * 2), 0, 3.6 + 8 * outExpo(out * 2), 1.7, 36, 0, color(AMBER, fade), color(BASALT, 0));
			for (int i = 0; i < 26; i++) {
				Vec3 v = onSphere(seed, i);
				c.shard(ground.add(v.x * (3 + out * 11), 1 + Math.abs(v.y) * out * 5 - out * out * 4, v.z * (3 + out * 11)), v, 0.42, 0.13, age * 9 + i, color(AMBER, fade));
			}
		}
	}

	private static void slab(FxCanvas c, Vec3 base, Vec3 side, Vec3 way, Vec3 up, double fade, double pulse, long seed) {
		Vec3 thick = way.scale(0.2);
		int dark = color(BASALT, fade * 0.6);
		int lit = color(AMBER, fade * 0.32);
		Vec3 top = up.add(side.scale((rand(seed, 3) - 0.5) * 0.5));
		for (int s = -1; s <= 1; s += 2) {
			Vec3 b = base.add(thick.scale(s));
			c.quad(FxSurface.FACET, b.subtract(side), b.add(side), b.add(side.scale(0.8)).add(top), b.subtract(side.scale(0.6)).add(up), dark, lit);
			Vec3 e = base.add(side.scale(s));
			c.quad(FxSurface.FACET, e.subtract(thick), e.add(thick), e.add(thick).add(up), e.subtract(thick).add(up), dark, lit);
		}
		Vec3 prev = base;
		for (int i = 1; i <= 4; i++) {
			Vec3 next = base.add(up.scale(i / 4.0)).add(side.scale((rand(seed, i) - 0.5) * 0.9)).add(thick.scale(-1.1));
			c.beam(FxSurface.BEAM, prev, next, 0.05, 0.05, color(AMBER, fade * pulse), color(AMBER, fade * pulse));
			prev = next;
		}
	}
}
