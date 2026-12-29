package dev.hollowmoon.client.fx;

import net.minecraft.world.phys.Vec3;

public interface FxEffect {
	Vec3 origin();

	double duration();

	/** @param age seconds since the effect began */
	void draw(FxCanvas canvas, double age);

	/** How far away this is drawn at least, whatever distance the player chose. For things that show the way. */
	default double reach() {
		return 0;
	}

	/** Called once per client tick for one-off beats such as screen shake. */
	default void tick(double age, double previousAge) {
	}
}
