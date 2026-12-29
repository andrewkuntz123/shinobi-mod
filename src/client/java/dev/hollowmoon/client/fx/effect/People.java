package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.jutsu.Sign;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** Light that stays on people: signs hanging in the air, open eyes, and the ghosts that foresight shows. */
public final class People {
	private static final int SILVER = 0xDFF6FF;
	private static final int DEEP = 0x5FA8D8;

	private People() {
	}

	public static void draw(FxCanvas c, float partial) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		boolean firstPerson = client.options.getCameraType().isFirstPerson();
		double time = (client.level.getGameTime() % 24000 + partial) / 20.0;
		Watched.weaves().forEach((id, weave) -> {
			Entity entity = client.level.getEntity(id);
			if (entity != null && !(firstPerson && entity == client.player)) {
				signs(c, entity, weave, partial, time);
			}
		});
		Watched.openEyes().forEach((id, phase) -> {
			Entity entity = client.level.getEntity(id);
			if (entity != null && !(firstPerson && entity == client.player) && !entity.isInvisible()) {
				eyes(c, entity, phase, partial, time);
			}
		});
		if (Watched.ownEyes() > 0) {
			for (LivingEntity foe : client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(24), e -> e instanceof Enemy && e.isAlive())) {
				foresee(c, foe, partial, time);
			}
		}
	}

	private static void signs(FxCanvas c, Entity entity, Watched.Weave weave, float partial, double time) {
		Vec3 facing = Vec3.directionFromRotation(0, entity.getYRot(partial));
		Vec3 at = entity.getPosition(partial).add(0, 1.25, 0).add(facing.scale(0.95));
		float progress = weave.progress(partial);
		double beat = progress - Math.floor(progress);
		Sign sign = weave.sign(partial);
		double pop = 0.42 + 0.2 * outExpo(beat * 1.6);
		c.glyph(sign, at, pop, 0.05, color(sign.color, 1 - beat * 0.45));
		c.sprite(FxSurface.BROKEN_RING, at, pop * 1.7, color(sign.color, 0.9 - beat * 0.5));
		c.sprite(FxSurface.GLOW, at, 0.9, color(sign.color, 0.5));
		c.disc(FxSurface.BROKEN_RING, entity.getPosition(partial).add(0, 0.06, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
			0.8 + 1.4 * progress / weave.jutsu.signs().size(), color(weave.jutsu.element().color, 0.8));
		for (int i = 0; i < 10; i++) {
			double a = time * 5 + i * Math.TAU / 10;
			double rise = (time * 1.4 + i * 0.37) % 1;
			Vec3 mote = entity.getPosition(partial).add(Math.cos(a) * (1.1 - rise * 0.6), rise * 2, Math.sin(a) * (1.1 - rise * 0.6));
			c.beam(FxSurface.BEAM, mote, mote.add(0, 0.28, 0), 0.04, 0, color(weave.jutsu.element().color, 1 - rise), color(0xFFFFFF, 0));
		}
	}

	private static void eyes(FxCanvas c, Entity entity, int phase, float partial, double time) {
		Vec3 look = entity.getViewVector(partial);
		Vec3 side = new Vec3(-look.z, 0, look.x);
		if (side.lengthSqr() < 0.001) {
			return;
		}
		side = side.normalize();
		Vec3 center = entity.getEyePosition(partial).add(look.scale(0.3)).add(0, 0.04, 0);
		Vec3 drift = entity.getPosition(partial).subtract(new Vec3(entity.xo, entity.yo, entity.zo)).scale(-2.2);
		for (int s = -1; s <= 1; s += 2) {
			Vec3 at = center.add(side.scale(0.13 * s));
			c.sprite(FxSurface.GLOW, at, 0.13 + phase * 0.03, color(SILVER, 0.95));
			c.beam(FxSurface.BEAM, at, at.add(drift).add(side.scale(0.14 * s)).add(0, 0.05 + 0.03 * Math.sin(time * 9 + s), 0), 0.035, 0, color(SILVER, 0.9), color(DEEP, 0));
		}
		if (phase == 4) {
			// Totality: a thin corona stands behind the head.
			Vec3 behind = entity.getEyePosition(partial).subtract(Vec3.directionFromRotation(0, entity.getYRot(partial)).scale(0.5)).add(0, 0.15, 0);
			c.sprite(FxSurface.BROKEN_RING, behind, 0.95 + 0.04 * Math.sin(time * 3), color(SILVER, 0.75));
		}
	}

	/** Half a second ahead of a moving enemy, drawn faintly. */
	private static void foresee(FxCanvas c, LivingEntity foe, float partial, double time) {
		Vec3 now = foe.getPosition(partial);
		Vec3 step = new Vec3(foe.getX() - foe.xo, 0, foe.getZ() - foe.zo);
		c.disc(FxSurface.BROKEN_RING, now.add(0, 0.06, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), foe.getBbWidth() * 0.9 + 0.3, color(SILVER, 0.5));
		if (step.lengthSqr() > 0.0009) {
			Vec3 facing = step.normalize();
			Silhouette.draw(c, now.add(step.scale(10)), facing, time, 0, DEEP, SILVER, 0.45);
			c.beam(FxSurface.BEAM, now.add(0, 0.1, 0), now.add(step.scale(10)).add(0, 0.1, 0), 0.05, 0.02, color(SILVER, 0.1), color(SILVER, 0.7));
		}
	}
}
