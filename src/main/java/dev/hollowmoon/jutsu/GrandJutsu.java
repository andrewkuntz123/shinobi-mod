package dev.hollowmoon.jutsu;

import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The large, slow, very visible techniques, and the three that belong to the owl. */
final class GrandJutsu {
	private GrandJutsu() {
	}

	static void init() {
		JutsuRegistry.register(new Jutsu("heaven_pinwheel", "Heaven's Pinwheel", Element.GALE, Rank.BLADE, 70, 400, List.of(Sign.FEATHER, Sign.SPARK, Sign.FEATHER), GrandJutsu::pinwheel));
		JutsuRegistry.register(new Jutsu("sunken_cathedral", "Sunken Cathedral", Element.TIDE, Rank.BLADE, 75, 440, List.of(Sign.WAVE, Sign.PEAK, Sign.WAVE), GrandJutsu::cathedral));
		JutsuRegistry.register(new Jutsu("stone_sundial", "Stone Sundial", Element.STONE, Rank.SHADE, 100, 700, List.of(Sign.PEAK, Sign.MOON, Sign.FLAME, Sign.PEAK), GrandJutsu::sundial));
		JutsuRegistry.register(new Jutsu("stitched_sky", "Stitched Sky", Element.VOLT, Rank.SHADE, 110, 700, List.of(Sign.SPARK, Sign.FEATHER, Sign.MOON, Sign.SPARK), GrandJutsu::stitchedSky));
		JutsuRegistry.register(new Jutsu("kiln_sun", "Kiln Sun", Element.EMBER, Rank.SHADE, 120, 800, List.of(Sign.FLAME, Sign.PEAK, Sign.FEATHER, Sign.FLAME), GrandJutsu::kilnSun));
		JutsuRegistry.register(new Jutsu("hollow_breath", "Hollow Breath", Element.HOLLOW, Rank.ECLIPSE, 140, 900, List.of(Sign.MOON, Sign.FLAME, Sign.WAVE, Sign.SPARK, Sign.MOON), GrandJutsu::hollowBreath));
		JutsuRegistry.registerOwl(new Jutsu("talon_fall", "Talon Fall", Element.HOLLOW, Rank.INITIATE, 0, 50, List.of(), GrandJutsu::talonFall));
		JutsuRegistry.registerOwl(new Jutsu("thousand_feathers", "Thousand Feathers", Element.HOLLOW, Rank.INITIATE, 0, 90, List.of(), GrandJutsu::feathers));
		JutsuRegistry.registerOwl(new Jutsu("hush", "Hush", Element.HOLLOW, Rank.INITIATE, 0, 160, List.of(), GrandJutsu::hush));
	}

	private static void shove(LivingEntity target, double x, double y, double z) {
		target.push(x, y, z);
		target.syncVelocity = true;
	}

	/** A wheel of wind as tall as a house rolls forward and carries people with it. */
	private static void pinwheel(CastContext c) {
		Vec3 way = c.flatLook();
		Vec3 start = c.caster().position().add(way.scale(3));
		c.show("heaven_pinwheel", start, way);
		for (int beat = 0; beat < 13; beat++) {
			Vec3 at = start.add(way.scale(beat * 2.2)).add(0, 1.5, 0);
			c.after(8 + beat * 4, () -> c.near(at, 4.4).forEach(target -> {
				c.hurt(target, 4);
				shove(target, way.x * 0.45, 0.28, way.z * 0.45);
			}));
		}
	}

	/** Pillars of water stand up around the enemy, close into a vault, and come down. */
	private static void cathedral(CastContext c) {
		Vec3 at = c.groundAim(28);
		c.show("sunken_cathedral", at, c.flatLook());
		for (int tick = 12; tick < 56; tick += 6) {
			c.after(tick, () -> c.near(at, 9.5).forEach(target -> {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 3), c.caster());
				Vec3 in = at.subtract(target.position()).scale(0.06);
				shove(target, in.x, 0.05, in.z);
			}));
		}
		c.after(58, () -> c.burst(at.add(0, 0.5, 0), 11, 32, 0.9));
	}

	/** Twelve standing stones fall in order, like an hour hand made of rubble. */
	private static void sundial(CastContext c) {
		Vec3 at = c.groundAim(26);
		c.show("stone_sundial", at, c.flatLook());
		for (int hour = 0; hour < 12; hour++) {
			double a = hour * Math.TAU / 12;
			Vec3 falls = at.add(Math.cos(a) * 5, 0.8, Math.sin(a) * 5);
			c.after(24 + hour * 3, () -> c.burst(falls, 4.2, 7, 0.5));
		}
		c.after(68, () -> c.burst(at.add(0, 0.6, 0), 9, 26, 1.3));
	}

	/** Lightning sews the clouds to the ground, stitch by stitch, and then the thread is pulled tight. */
	private static void stitchedSky(CastContext c) {
		Vec3 at = c.groundAim(36);
		c.show("stitched_sky", at, Vec3.ZERO);
		for (int stitch = 0; stitch < 14; stitch++) {
			double a = stitch * 2.399963;
			double r = 2 + 8.5 * Math.sqrt(stitch / 14.0);
			Vec3 hit = at.add(Math.cos(a) * r, 0.8, Math.sin(a) * r);
			c.after(16 + stitch * 3, () -> c.near(hit, 3.4).forEach(target -> {
				c.hurt(target, 9);
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3), c.caster());
			}));
		}
		c.after(66, () -> c.burst(at.add(0, 1, 0), 11, 24, -0.7));
	}

	/** A small sun is fired like a pot, cracks, and goes off. */
	private static void kilnSun(CastContext c) {
		Vec3 at = c.groundAim(36);
		c.show("kiln_sun", at, Vec3.ZERO);
		for (int tick = 20; tick < 62; tick += 7) {
			c.after(tick, () -> c.near(at, 10).forEach(target -> {
				c.hurt(target, 2);
				target.igniteForSeconds(4);
			}));
		}
		c.after(68, () -> {
			c.burst(at.add(0, 1, 0), 13, 46, 1.7);
			c.near(at, 13).forEach(target -> target.igniteForSeconds(8));
		});
	}

	/** What Hollowmaw did to the spire, from a much smaller mouth. The caster's own eyes steer it while it lasts. */
	private static void hollowBreath(CastContext c) {
		c.show("hollow_breath", c.eye(), c.look());
		c.caster().addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3, true, false, false));
		for (int beat = 0; beat < 9; beat++) {
			boolean end = beat == 8;
			c.after(18 + beat * 4, () -> {
				Set<LivingEntity> struck = new HashSet<>();
				CastContext now = new CastContext(c.level(), c.caster(), c.power());
				Vec3 hit = now.aim(44);
				double far = hit.distanceTo(now.eye());
				for (double d = 2; d < far + 2; d += 2.5) {
					now.near(now.eye().add(now.look().scale(d)), 2.4).stream().filter(struck::add).forEach(target -> {
						now.hurt(target, 5);
						shove(target, now.look().x * 0.25, 0.05, now.look().z * 0.25);
					});
				}
				if (end) {
					now.burst(hit, 5, 16, 1);
				}
			});
		}
	}

	private static void talonFall(CastContext c) {
		Vec3 at = c.groundAim(22);
		c.show("talon_fall", at, c.flatLook());
		Vessel.strain(c.caster(), 5);
		c.after(9, () -> c.burst(at.add(0, 0.8, 0), 6.5, 24, 1.1));
	}

	private static void feathers(CastContext c) {
		c.show("thousand_feathers", c.eye().add(0, 1.2, 0), c.look());
		Vessel.strain(c.caster(), 8);
		for (int beat = 0; beat < 8; beat++) {
			c.after(4 + beat * 3, () -> c.near(c.eye(), 26).stream()
				.filter(target -> target.getBoundingBox().getCenter().subtract(c.eye()).normalize().dot(c.look()) > 0.86)
				.forEach(target -> c.hurt(target, 4.5F)));
		}
	}

	/** Every sound within sixteen blocks stops. So does everyone in it. */
	private static void hush(CastContext c) {
		Vec3 at = c.caster().position().add(0, 1.5, 0);
		c.show("hush", at, Vec3.ZERO);
		Vessel.strain(c.caster(), 12);
		c.after(8, () -> c.near(at, 16).forEach(target -> {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 9), c.caster());
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 9), c.caster());
			target.setDeltaMovement(Vec3.ZERO);
			target.syncVelocity = true;
		}));
		c.after(48, () -> c.near(at, 16).forEach(target -> c.hurt(target, 18)));
	}
}
