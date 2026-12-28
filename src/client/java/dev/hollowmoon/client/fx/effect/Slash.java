package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Melee strokes. Hits 1 to 3 cut at different angles; hit 4 throws a column of light upward. */
public record Slash(Vec3 origin, Vec3 look, int hit, long seed) implements FxEffect {
	@Override
	public double duration() {
		return hit == 4 ? 0.9 : 0.35;
	}

	@Override
	public void tick(double age, double before) {
		if (before == 0 && hit == 4) {
			ScreenShake.add(origin, 0.35, 14);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double k = age / duration();
		double fade = 1 - k * k;
		Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
		Vec3 up = right.cross(look);
		double tilt = hit == 1 ? 0.5 : hit == 2 ? -0.6 : hit == 3 ? 0.05 : 1.4;
		Vec3 a = right.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
		double size = hit == 4 ? 2.2 : 1.5;
		double from = -1.25;
		double sweep = 2.5 * outExpo(k * 1.6);
		Vec3 center = origin.subtract(look.scale(0.9));
		for (int i = 0; i < 12; i++) {
			double t0 = from + sweep * i / 12;
			double t1 = from + sweep * (i + 1) / 12;
			double w0 = 0.45 * Math.sin(Math.PI * i / 12);
			double w1 = 0.45 * Math.sin(Math.PI * (i + 1) / 12);
			Vec3 d0 = a.scale(Math.sin(t0)).add(look.scale(Math.cos(t0)));
			Vec3 d1 = a.scale(Math.sin(t1)).add(look.scale(Math.cos(t1)));
			c.quad(FxSurface.FLOW, center.add(d0.scale(size - w0)), center.add(d0.scale(size)), center.add(d1.scale(size)), center.add(d1.scale(size - w1)),
				i / 12.0, (i + 1) / 12.0, color(0x8FA2FF, fade), color(0xDCE4FF, fade));
			c.beam(FxSurface.BEAM, center.add(d0.scale(size)), center.add(d1.scale(size)), 0.035, 0.035, color(0xFFFFFF, fade), color(0xFFFFFF, fade));
		}
		if (hit == 4) {
			c.band(FxSurface.FLOW, origin.add(0, -0.9, 0), 0.7, 0, 0.35, 5 * outExpo(k * 1.5), 14, age * 9, color(0x8FA2FF, fade * 0.8), color(0xDCE4FF, 0));
			c.sprite(FxSurface.BROKEN_RING, origin, 0.5 + 2.6 * outExpo(k * 1.4), color(0xDCE4FF, fade));
			for (int i = 0; i < 12; i++) {
				Vec3 v = onSphere(seed, i);
				c.beam(FxSurface.BEAM, origin.add(v.scale(0.6 + k * 1.4)), origin.add(v.scale(0.9 + k * 2.8)), 0.05, 0, color(0xFFFFFF, fade), color(0x8FA2FF, 0));
			}
		}
	}
}
