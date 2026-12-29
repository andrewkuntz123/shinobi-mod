package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Both techniques break over the loser at once. */
public record ClashEnd(Vec3 origin, Vec3 way, int winner, int loser, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 1.4;
	}

	@Override
	public void tick(double age, double previousAge) {
		if (previousAge == 0) {
			ScreenShake.add(origin, 1.1, 50);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 0.3, 1.4);
		double open = outExpo(age * 2.4);
		Vec3 f = way.normalize();
		Vec3 x = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : f.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 y = x.cross(f);
		for (int i = 0; i < 4; i++) {
			c.disc(FxSurface.BROKEN_RING, origin.add(f.scale(i * 2.2 * open)), x, y, (2 + i * 1.5) * open, color(i % 2 == 0 ? winner : loser, fade));
		}
		c.sprite(FxSurface.GLOW, origin, 5.5 * open, color(winner, fade));
		c.sprite(FxSurface.GLOW, origin, 2.6 * open, color(0xFFFFFF, fade));
		c.beam(FxSurface.FLOW, origin.subtract(f.scale(2)), origin.add(f.scale(11 * open)), 1.5 * fade, 2.6 * fade, color(winner, fade), color(winner, 0));
		for (int i = 0; i < 34; i++) {
			Vec3 dir = onSphere(seed, i).add(f.scale(0.9)).normalize();
			double far = (2 + 9 * rand(seed, i + 70)) * open;
			c.beam(FxSurface.BEAM, origin.add(dir.scale(far * 0.55)), origin.add(dir.scale(far)), 0.09 * fade, 0, color(i % 3 == 0 ? loser : winner, fade), color(0xFFFFFF, 0));
		}
	}
}
