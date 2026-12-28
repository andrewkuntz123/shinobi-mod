package dev.hollowmoon.client.fx;

import net.minecraft.world.phys.Vec3;

public interface FxEffect {
	Vec3 origin();

	double duration();

	/** @param age seconds since the effect began */
	void draw(FxCanvas canvas, double age);

	/** Called once per client tick for one-off beats such as screen shake. */
	default void tick(double age, double previousAge) {
	}
}
