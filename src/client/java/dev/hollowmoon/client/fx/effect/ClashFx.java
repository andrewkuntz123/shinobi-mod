package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.client.state.Watched;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Two techniques locked head to head. The meeting point slides toward whoever is losing. */
public record ClashFx(Vec3 origin, Vec3 end, int near, int far, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 2.55;
	}

	private Vec3 meeting(double age) {
		double share = 0.5 + 0.05 * Math.sin(age * 9);
		Minecraft client = Minecraft.getInstance();
		if (Watched.clashing() && client.player != null) {
			boolean ours = client.player.position().distanceToSqr(origin) < client.player.position().distanceToSqr(end);
			share = Math.clamp(ours ? Watched.balance() : 1 - Watched.balance(), 0.12F, 0.88F) + 0.012 * Math.sin(age * 40);
		}
		return origin.lerp(end, share).add(0, -0.25, 0);
	}

	@Override
	public void tick(double age, double previousAge) {
		ScreenShake.add(meeting(age), previousAge == 0 ? 0.7 : 0.07, 30);
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 2.35, 2.55);
		double grow = 0.65 + 0.3 * age;
		Vec3 at = meeting(age);
		// Starts at arm's length, so neither fighter is looking through their own beam.
		Vec3 way = end.subtract(origin).normalize();
		side(c, origin.add(way.scale(1.3)).add(0, -0.6, 0), at, near, age, fade, 0);
		side(c, end.subtract(way.scale(1.3)).add(0, -0.6, 0), at, far, age, fade, 60);
		Vec3 across = Math.abs(way.y) > 0.95 ? new Vec3(1, 0, 0) : way.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 up = across.cross(way);
		c.sprite(FxSurface.GLOW, at, 1.7 * grow, color(near, fade));
		c.sprite(FxSurface.GLOW, at, 1.3 * grow, color(far, fade));
		c.sprite(FxSurface.GLOW, at, 0.8 * grow, color(0xFFFFFF, fade));
		c.disc(FxSurface.BROKEN_RING, at, across, up, (1.6 + 0.2 * Math.sin(age * 30)) * grow, color(0xFFFFFF, fade));
		for (int ring = 0; ring < 3; ring++) {
			double k = (age * 1.6 + ring / 3.0) % 1;
			c.disc(FxSurface.BROKEN_RING, at, across, up, 1 + 2.8 * k, color(ring % 2 == 0 ? near : far, fade * 0.7 * (1 - k)));
		}
		int step = (int) (age * 24);
		for (int i = 0; i < 9; i++) {
			// Arcs that jump to a new place many times a second.
			double a = rand(seed + step, i) * Math.TAU;
			Vec3 ray = across.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
			Vec3 last = at;
			for (int joint = 1; joint <= 4; joint++) {
				Vec3 next = at.add(ray.scale(joint * 0.75 * grow)).add(onSphere(seed + step, i * 5 + joint).scale(0.32));
				c.beam(FxSurface.BEAM, last, next, 0.07, 0.04, color(i % 2 == 0 ? near : far, fade), color(0xFFFFFF, fade * (1 - joint * 0.2)));
				last = next;
			}
		}
		for (int i = 0; i < 24; i++) {
			double k = (age * 2.2 + rand(seed, i)) % 1;
			Vec3 spark = at.add(onSphere(seed, i + 200).scale(0.4 + 3.4 * k)).add(0, -1.5 * k * k, 0);
			c.shard(spark, onSphere(seed, i + 200), 0.2 * (1 - k), 0.06, age * 9, color(i % 2 == 0 ? near : far, fade));
		}
	}

	private void side(FxCanvas c, Vec3 from, Vec3 at, int tint, double age, double fade, int salt) {
		c.beam(FxSurface.FLOW, from, at, 0.5, 0.95, color(tint, fade * 0.95), color(tint, fade));
		c.beam(FxSurface.BEAM, from, at, 0.2, 0.42, color(0xFFFFFF, fade), color(tint, fade));
		Vec3 axis = at.subtract(from);
		if (axis.lengthSqr() < 0.2) {
			return;
		}
		Vec3 f = axis.normalize();
		Vec3 x = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : f.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 y = x.cross(f);
		for (int strand = 0; strand < 3; strand++) {
			Vec3 last = null;
			for (int i = 0; i <= 16; i++) {
				double k = i / 16.0;
				double a = k * 7 - age * 14 + strand * Math.TAU / 3 + salt;
				double r = 0.12 + 0.6 * k;
				Vec3 p = from.lerp(at, k).add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r));
				if (last != null) {
					c.beam(FxSurface.BEAM, last, p, 0.06, 0.06, color(tint, fade), color(tint, fade));
				}
				last = p;
			}
		}
	}
}
