package dev.hollowmoon.client.fx;

import net.minecraft.world.phys.Vec3;

public final class FxMath {
	private FxMath() {
	}

	public static double ramp(double t, double from, double to) {
		double x = Math.clamp((t - from) / (to - from), 0.0, 1.0);
		return x * x * (3 - 2 * x);
	}

	public static double outExpo(double x) {
		return x >= 1 ? 1 : 1 - Math.pow(2, -10 * Math.max(0, x));
	}

	/** Stable pseudo-random value in 0..1. */
	public static double rand(long seed, int i) {
		long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL;
		h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
		return ((h ^ h >>> 32) & 0xFFFFFF) / (double) 0x1000000;
	}

	public static Vec3 onSphere(long seed, int i) {
		double y = rand(seed, i * 2) * 2 - 1;
		double a = rand(seed, i * 2 + 1) * Math.TAU;
		double r = Math.sqrt(1 - y * y);
		return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
	}
}
