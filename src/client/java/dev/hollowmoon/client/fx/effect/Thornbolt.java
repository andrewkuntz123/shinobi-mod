package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A thrown spike of lightning that branches out like a bramble where it lands. */
public record Thornbolt(Vec3 origin, Vec3 target, long seed) implements FxEffect {
	private static final int VIOLET = 0x9B5CFF;
	private static final int WHITE = 0xEDE6FF;

	@Override
	public double duration() {
		return 1.5;
	}

	@Override
	public void tick(double age, double before) {
		if (before < 0.15 && age >= 0.15) {
			ScreenShake.add(target, 0.6, 40);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double reach = Math.min(1, age / 0.15);
		double fade = 1 - ramp(age, 0.5, 1.5);
		long frame = seed + (long) (age * 24);
		Vec3 head = origin.lerp(target, reach);
		for (int i = 0; i < 3; i++) {
			arc(c, origin, head, 0.9, 14, 0.2 - i * 0.05, frame + i * 31, fade);
		}
		Vec3 dir = target.subtract(origin).normalize();
		c.shard(head, dir, 1.7, 0.24, age * 20, color(WHITE, fade * 0.6));
		c.sprite(FxSurface.GLOW, origin, 1.6, color(VIOLET, fade));
		if (reach >= 1) {
			double t = age - 0.15;
			c.sprite(FxSurface.GLOW, target, 5 * Math.max(0.3, 1 - t * 3), color(VIOLET, Math.max(0.12 * fade, 0.8 - t * 5)));
			c.sprite(FxSurface.BROKEN_RING, target, 1 + 6 * outExpo(t * 1.6), color(VIOLET, fade));
			for (int i = 0; i < 12; i++) {
				Vec3 out = onSphere(seed, i);
				Vec3 tip = target.add(out.scale((3 + rand(seed, i + 50) * 4) * outExpo(t * 5)));
				arc(c, target, tip, 0.7, 7, 0.11, frame + i * 97, fade);
				Vec3 fork = target.lerp(tip, 0.55);
				arc(c, fork, fork.add(onSphere(seed + 3, i).scale(1.8)), 0.4, 4, 0.06, frame + i * 53, fade);
			}
		}
	}

	private static void arc(FxCanvas c, Vec3 a, Vec3 b, double jitter, int steps, double width, long seed, double alpha) {
		Vec3 prev = a;
		for (int i = 1; i <= steps; i++) {
			double k = i / (double) steps;
			Vec3 next = a.lerp(b, k).add(onSphere(seed, i).scale(jitter * Math.sin(k * Math.PI)));
			c.beam(FxSurface.BEAM, prev, next, width * 3, width * 3, color(VIOLET, alpha * 0.16), color(VIOLET, alpha * 0.16));
			c.beam(FxSurface.BEAM, prev, next, width, width, color(WHITE, alpha), color(WHITE, alpha));
			prev = next;
		}
	}
}
