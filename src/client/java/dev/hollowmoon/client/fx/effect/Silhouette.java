package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A person drawn in a few strokes of light. Shared by doubles and afterimages. */
final class Silhouette {
	private Silhouette() {
	}

	static void draw(FxCanvas c, Vec3 feet, Vec3 facing, double age, double lift, int core, int edge, double alpha) {
		Vec3 side = new Vec3(-facing.z, 0, facing.x).normalize();
		Vec3 hip = feet.add(0, 0.8 + lift, 0);
		Vec3 neck = feet.add(0, 1.45 + lift * 1.4, 0);
		Vec3 head = feet.add(0, 1.72 + lift * 1.6, 0);
		c.beam(FxSurface.FLOW, hip, neck, 0.2, 0.32, color(core, alpha), color(core, alpha));
		c.beam(FxSurface.FLOW, hip.add(0, 0.1, 0), feet.add(0, lift * 0.4, 0), 0.24, 0.42, color(core, alpha * 0.9), color(core, alpha * 0.15));
		for (int s = -1; s <= 1; s += 2) {
			Vec3 shoulder = neck.add(side.scale(0.3 * s));
			Vec3 elbow = shoulder.add(side.scale(0.16 * s)).add(0, -0.34, 0);
			Vec3 hand = elbow.add(facing.scale(0.4)).add(side.scale(-0.3 * s)).add(0, 0.08, 0);
			c.beam(FxSurface.FLOW, shoulder, elbow, 0.12, 0.12, color(core, alpha), color(core, alpha));
			c.beam(FxSurface.FLOW, elbow, hand, 0.12, 0.08, color(core, alpha), color(edge, alpha));
			c.beam(FxSurface.BEAM, feet.add(side.scale(0.34 * s)).add(0, lift * 0.4, 0), shoulder, 0.03, 0.03, color(edge, 0), color(edge, alpha));
		}
		c.sprite(FxSurface.GLOW, head, 0.34, color(core, alpha));
		c.sprite(FxSurface.BROKEN_RING, head, 0.36, color(edge, alpha));
		Vec3 tail = neck.subtract(facing.scale(0.7 + 0.1 * Math.sin(age * 5))).add(side.scale(0.15 * Math.sin(age * 7))).add(0, -0.15, 0);
		c.beam(FxSurface.FLOW, neck.subtract(facing.scale(0.15)), tail, 0.1, 0.05, color(edge, alpha), color(edge, 0));
	}
}
