package dev.hollowmoon.client.fx;

import net.minecraft.world.phys.Vec3;

/** Another effect, drawn several times its usual size. */
record Enlarged(FxEffect effect, double times) implements FxEffect {
	@Override
	public Vec3 origin() {
		return effect.origin();
	}

	@Override
	public double duration() {
		return effect.duration();
	}

	@Override
	public double reach() {
		return effect.reach() * times;
	}

	@Override
	public void draw(FxCanvas canvas, double age) {
		canvas.enlarge(origin(), times);
		effect.draw(canvas, age);
		canvas.enlarge(origin(), 1);
	}

	@Override
	public void tick(double age, double previousAge) {
		effect.tick(age, previousAge);
	}
}
