package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.MawLimb;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.story.Script;
import dev.hollowmoon.jutsu.Sign;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.seal.Vessel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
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
		WakingMaw maw = null;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WakingMaw found) {
				maw = found;
			}
		}
		MawFight.rage = maw != null && maw.phase() == 3;
		if (client.level.dimension() == InnerMoon.KEY) {
			inside(c, client, maw, partial);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Hollowmaw) {
				double tick = Theater.time(partial);
				double size = Theater.playing() ? Script.size(tick) : 1;
				Vec3 body = (Theater.playing() ? Theater.center().add(Script.pose(tick).at()) : entity.getPosition(partial)).add(0, 14 * size, 0);
				c.halo(body, 40 * size, 16 * size, color(0x5A48D8, 0.75));
				c.halo(body.add(0, 4 * size, 0), 24 * size, 14 * size, color(0x9FC4FF, 0.45));
			}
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
		Watched.owls().forEach((id, owl) -> {
			Entity entity = client.level.getEntity(id);
			if (entity != null && owl.stage() > 0) {
				owl(c, entity, owl, partial, time, firstPerson && entity == client.player);
			}
		});
		Watched.walls().forEach((id, mode) -> {
			Entity entity = client.level.getEntity(id);
			if (entity != null) {
				soles(c, entity.getPosition(partial), time, 0x8FD8FF);
			}
		});
		for (Player walker : client.level.players()) {
			if (Stride.onWater(walker)) {
				Vec3 at = walker.getPosition(partial).add(0, 0.04, 0);
				for (int i = 0; i < 3; i++) {
					double k = (time * 0.9 + i / 3.0) % 1;
					c.disc(FxSurface.BROKEN_RING, at, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 0.3 + 1.3 * k, color(0x9FE8FF, 0.75 * (1 - k)));
				}
			}
		}
		if (Watched.ownEyes() > 0) {
			for (LivingEntity foe : client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(24), e -> e instanceof Enemy && e.isAlive())) {
				foresee(c, foe, partial, time);
			}
		}
	}

	/** What belongs to the fight in the moon for as long as it lasts. */
	private static void inside(FxCanvas c, Minecraft client, WakingMaw maw, float partial) {
		double now = (client.level.getGameTime() % 240000 + partial) / 20.0;
		int phase = maw == null ? 1 : maw.phase();
		MawFight.sky(c, now, phase);
		if (maw != null) {
			double size = maw.size(partial);
			Vec3 body = maw.getPosition(partial).add(0, 13 * size, 0);
			c.halo(body, 38 * size, 15 * size, color(phase == 3 ? 0xD8304A : 0x5A48D8, 0.7));
			c.halo(body.add(0, 3 * size, 0), 22 * size, 13 * size, color(phase == 3 ? 0xFF9A5A : 0x9FC4FF, 0.4));
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MawLimb limb) {
				MawFight.limb(c, limb.getPosition(partial), limb.isHeart(), maw == null ? null : WakingMaw.rump(maw.getPosition(partial), maw.getYRot(partial)), phase, now, limb.getId());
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

	private static void owl(FxCanvas c, Entity entity, Watched.OwlState owl, float partial, double time, boolean own) {
		Vec3 feet = entity.getPosition(partial);
		Vec3 facing = Vec3.directionFromRotation(0, entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot(partial));
		boolean airborne = !entity.onGround();
		if (own) {
			// From inside she is only the edges of two wings and what falls off them.
			Vec3 look = Vec3.directionFromRotation(0, entity.getYRot(partial));
			Vec3 out = look.cross(new Vec3(0, 1, 0));
			double size = owl.stage() == Vessel.LOOSED ? 3.4 : 1.2;
			for (int s = -1; s <= 1 && owl.stage() == Vessel.LOOSED; s += 2) {
				double beat = airborne ? 0.55 * Math.sin(time * 7) : 0.15 * Math.sin(time * 1.8);
				Owl.wing(c, entity.getEyePosition(partial).add(out.scale(1.5 * s)).add(look.scale(1.6)).add(0, 0.35, 0), look, out.scale(s), size, beat, 1, 0.5);
			}
			for (int i = 0; i < 14; i++) {
				double k = (time * 0.35 + rand(5, i)) % 1;
				double a = rand(5, i + 20) * Math.TAU + time * 0.4;
				Vec3 at = feet.add(Math.cos(a) * 2.6, 3 - 3 * k, Math.sin(a) * 2.6);
				Vec3 way = new Vec3(Math.cos(time * 2 + i), -0.6, Math.sin(time * 2 + i)).normalize();
				c.feather(at, way, way.cross(new Vec3(0, 1, 0)).normalize(), 0.34, 0.1, color(owl.wild() ? Owl.BLOOD : Owl.SNOW, 0.8 * Math.sin(k * Math.PI)), color(Owl.DUSK, 0.6 * Math.sin(k * Math.PI)));
			}
			return;
		}
		if (owl.stage() == Vessel.LOOSED) {
			double flap = airborne ? 0.75 * Math.sin(time * 7) : 0.25 + 0.12 * Math.sin(time * 1.8);
			Owl.draw(c, feet, facing, time, owl.wild() ? 1.12 : 1, flap, airborne ? 1 : 0.62, 0.62, owl.wild());
		} else {
			Owl.mantle(c, feet, facing, time, Math.clamp(owl.leak() / 100, 0.0, 1.0));
		}
	}

	/** Sparks where chakra holds a foot to something it should slide off. */
	private static void soles(FxCanvas c, Vec3 feet, double time, int tint) {
		for (int i = 0; i < 8; i++) {
			double k = (time * 3 + i / 8.0) % 1;
			double a = i * 2.4;
			Vec3 at = feet.add(Math.cos(a) * 0.35, 0.05 - k * 0.7, Math.sin(a) * 0.35);
			c.beam(FxSurface.BEAM, at, at.add(0, 0.3, 0), 0.05, 0.01, color(0xFFFFFF, 1 - k), color(tint, 0));
		}
		c.sprite(FxSurface.GLOW, feet.add(0, 0.1, 0), 0.7, color(tint, 0.7));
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
