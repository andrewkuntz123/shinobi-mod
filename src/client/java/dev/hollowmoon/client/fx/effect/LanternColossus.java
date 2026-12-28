package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Ultimate: a stacked-lantern giant with a burning heart, a lantern head and four banner arms. */
public record LanternColossus(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
	private static final int PAPER = 0xFFB86B;
	private static final int ROSE = 0xFF4F7B;
	private static final int MOON = 0xDCE4FF;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final double[] HEIGHT = {0, 2.2, 4.6, 7.2, 9.8, 11.8};
	private static final double[] RADIUS = {3.4, 2.5, 2.9, 3.7, 3.3, 1.2};

	@Override
	public double duration() {
		return 10;
	}

	@Override
	public void tick(double age, double before) {
		if (age < 1.9) {
			ScreenShake.add(origin, 0.09, 50);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double rise = ramp(age, 0.2, 1.9);
		double alpha = rise * (1 - ramp(age, 8.6, 10));
		double sway = Math.sin(age * 1.3) * 0.25;
		Vec3 f = new Vec3(facing.x, 0, facing.z).normalize();
		Vec3 side = f.cross(UP);
		Vec3 base = origin.subtract(f.scale(4)).add(0, 0.4 - 4 * (1 - rise), 0);
		c.disc(FxSurface.BROKEN_RING, origin.subtract(f.scale(4)).add(0, 0.07, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 9 * rise, color(ROSE, alpha));

		for (int i = 0; i < 5; i++) {
			Vec3 at = base.add(side.scale(sway * i * 0.3));
			double y0 = HEIGHT[i] * rise;
			double y1 = HEIGHT[i + 1] * rise;
			double belly = Math.max(RADIUS[i], RADIUS[i + 1]) + 0.45;
			double mid = (y0 + y1) / 2;
			c.band(FxSurface.FLOW, at, RADIUS[i], y0, belly, mid, 14, age * 0.15, color(ROSE, alpha * 0.55), color(PAPER, alpha * 0.8));
			c.band(FxSurface.FLOW, at, belly, mid, RADIUS[i + 1], y1, 14, age * 0.15, color(PAPER, alpha * 0.8), color(ROSE, alpha * 0.55));
			c.band(FxSurface.BEAM, at, RADIUS[i], y0 - 0.14, RADIUS[i], y0 + 0.14, 28, 0, color(PAPER, alpha), color(PAPER, alpha));
			c.band(FxSurface.BEAM, at, belly, mid - 0.06, belly, mid + 0.06, 28, 0, color(ROSE, alpha), color(ROSE, alpha));
		}

		double beat = 1 + 0.18 * Math.pow(Math.abs(Math.sin(age * 2.6)), 6);
		Vec3 heart = base.add(0, 8.3 * rise, 0);
		c.sprite(FxSurface.GLOW, heart, 5.2 * beat, color(ROSE, alpha * 0.65));
		c.sprite(FxSurface.GLOW, heart, 1.8 * beat, color(PAPER, alpha * 0.9));

		Vec3 head = base.add(side.scale(sway * 1.7)).add(0, 14 * rise, 0);
		c.band(FxSurface.FACET, head, 0.7, -1.5, 1.7, 0, 6, 0.5, color(PAPER, alpha), color(PAPER, alpha));
		c.band(FxSurface.FACET, head, 1.7, 0, 0.7, 1.5, 6, 0.5, color(PAPER, alpha), color(PAPER, alpha));
		c.band(FxSurface.FACET, head, 2.7, 1.3, 0.1, 2.9, 6, 0.5, color(ROSE, alpha), color(MOON, alpha));
		c.sprite(FxSurface.GLOW, head, 2.8, color(PAPER, alpha));
		c.disc(FxSurface.BROKEN_RING, head.subtract(f.scale(1.6)), side, UP, 5.2 * rise, color(MOON, alpha));

		for (int arm = 0; arm < 4; arm++) {
			double way = arm % 2 == 0 ? 1 : -1;
			boolean upper = arm < 2;
			Vec3 prev = base.add(side.scale(way * 3)).add(0, (upper ? 10.4 : 7.4) * rise, 0);
			for (int s = 1; s <= 12; s++) {
				double k = s / 12.0;
				double wave = Math.sin(age * 2.4 - k * 5 + arm * 1.3);
				Vec3 next = prev.add(side.scale(way * 0.62 * rise))
					.add(0, ((upper ? 0.55 - k * 1.15 : -0.1 - k * 0.35) + wave * 0.22) * rise, 0)
					.add(f.scale((k * 0.6 + wave * 0.12) * rise));
				Vec3 drop0 = new Vec3(0, -(1.5 + 0.5 * k), 0);
				Vec3 drop1 = new Vec3(0, -(1.5 + 0.5 * (k + 1 / 12.0)), 0);
				c.quad(FxSurface.FLOW, prev, prev.add(drop0), next.add(drop1), next, (s - 1) * 0.3, s * 0.3, color(PAPER, alpha * 0.9), color(ROSE, alpha * 0.9));
				c.beam(FxSurface.BEAM, prev, next, 0.16, 0.16, color(MOON, alpha), color(MOON, alpha));
				prev = next;
			}
			Vec3 lamp = prev.add(0, -1.2, 0);
			c.band(FxSurface.FACET, lamp, 0.3, -0.8, 0.8, 0, 6, age, color(PAPER, alpha), color(PAPER, alpha));
			c.band(FxSurface.FACET, lamp, 0.8, 0, 0.3, 0.8, 6, age, color(PAPER, alpha), color(PAPER, alpha));
			c.sprite(FxSurface.GLOW, lamp, 2.2, color(PAPER, alpha));
		}

		for (int i = 0; i < 48; i++) {
			double life = (age * 0.22 + rand(seed, i)) % 1;
			double a = rand(seed, i + 70) * Math.TAU + life * 2;
			double r = 3 + rand(seed, i + 140) * 5;
			c.sprite(FxSurface.GLOW, base.add(Math.cos(a) * r, life * 17, Math.sin(a) * r), 0.32, color(PAPER, Math.sin(life * Math.PI) * alpha));
		}
	}
}
