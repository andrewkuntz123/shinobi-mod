package dev.hollowmoon.jutsu;

import dev.hollowmoon.entity.Beast;
import dev.hollowmoon.progression.Rank;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class JutsuRegistry {
	private static final Map<String, Jutsu> ALL = new LinkedHashMap<>();
	private static final Map<String, Jutsu> OWL = new LinkedHashMap<>();

	private JutsuRegistry() {
	}

	public static void init() {
		register(new Jutsu("crescent_gale", "Crescent Gale", Element.GALE, Rank.INITIATE, 18, 50, List.of(Sign.FEATHER, Sign.MOON), JutsuRegistry::crescentGale));
		register(new Jutsu("thornbolt", "Thornbolt", Element.VOLT, Rank.INITIATE, 26, 90, List.of(Sign.SPARK, Sign.PEAK), JutsuRegistry::thornbolt));
		register(new Jutsu("coilwave", "Coilwave", Element.TIDE, Rank.LANTERN, 32, 130, List.of(Sign.WAVE, Sign.FEATHER, Sign.WAVE), JutsuRegistry::coilwave));
		register(new Jutsu("cinder_bloom", "Cinder Bloom", Element.EMBER, Rank.LANTERN, 42, 200, List.of(Sign.FLAME, Sign.FEATHER, Sign.FLAME), JutsuRegistry::cinderBloom));
		register(new Jutsu("basalt_crown", "Basalt Crown", Element.STONE, Rank.BLADE, 60, 360, List.of(Sign.PEAK, Sign.WAVE, Sign.PEAK), JutsuRegistry::basaltCrown));
		register(new Jutsu("ink_doubles", "Ink Doubles", Element.HOLLOW, Rank.BLADE, 55, 420, List.of(Sign.MOON, Sign.WAVE, Sign.MOON), InkDoubles::cast));
		register(new Jutsu("moonfall", "Moonfall", Element.HOLLOW, Rank.BLADE, 85, 500, List.of(Sign.MOON, Sign.PEAK, Sign.FLAME, Sign.MOON), JutsuRegistry::moonfall));
		register(new Jutsu("beast_call", "Beast Call", Element.HOLLOW, Rank.BLADE, 90, 1200, List.of(Sign.MOON, Sign.FEATHER, Sign.PEAK, Sign.WAVE), Beast::call));
		register(new Jutsu("lantern_colossus", "Lantern Colossus", Element.HOLLOW, Rank.SHADE, 150, 1800, List.of(Sign.FLAME, Sign.FEATHER, Sign.PEAK, Sign.SPARK, Sign.MOON), JutsuRegistry::lanternColossus));
		GrandJutsu.init();
	}

	public static void register(Jutsu jutsu) {
		if (ALL.putIfAbsent(jutsu.id(), jutsu) != null) {
			throw new IllegalStateException("Duplicate technique: " + jutsu.id());
		}
	}

	/** Techniques that exist only while the owl is loose. */
	static void registerOwl(Jutsu jutsu) {
		OWL.put(jutsu.id(), jutsu);
	}

	public static Collection<Jutsu> owl() {
		return OWL.values();
	}

	public static Jutsu get(String id) {
		return ALL.getOrDefault(id, OWL.get(id));
	}

	public static Collection<Jutsu> all() {
		return ALL.values();
	}

	private static void crescentGale(CastContext c) {
		Vec3 dir = c.look();
		Vec3 start = c.eye().add(dir.scale(1.5));
		c.show("crescent_gale", start, dir);
		for (int wave = 0; wave < 3; wave++) {
			Set<LivingEntity> struck = new HashSet<>();
			for (int step = 0; step < 9; step++) {
				Vec3 at = start.add(dir.scale(step * 2.4 + 1));
				c.after(1 + wave * 4 + step * 2, () -> c.near(at, 3.2).stream().filter(struck::add).forEach(target -> {
					c.hurt(target, 3.5F);
					target.push(dir.x * 0.45, 0.12, dir.z * 0.45);
					target.syncVelocity = true;
				}));
			}
		}
	}

	private static void thornbolt(CastContext c) {
		Vec3 hit = c.aim(32);
		c.show("thornbolt", c.eye().add(c.look().scale(1.2)).add(0, -0.3, 0), hit);
		c.after(3, () -> {
			List<LivingEntity> targets = new ArrayList<>(c.near(hit, 6));
			targets.sort((a, b) -> Double.compare(a.distanceToSqr(hit), b.distanceToSqr(hit)));
			float damage = 11;
			for (LivingEntity target : targets.subList(0, Math.min(5, targets.size()))) {
				c.hurt(target, damage);
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2), c.caster());
				damage *= 0.75F;
			}
		});
	}

	private static void coilwave(CastContext c) {
		Vec3 hit = c.aim(22);
		c.show("coilwave", c.eye().add(c.look().scale(1.2)).add(0, -0.3, 0), hit);
		c.after(6, () -> {
			for (LivingEntity target : c.near(hit, 3.5)) {
				c.hurt(target, 7);
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), c.caster());
				for (int pull = 0; pull < 6; pull++) {
					c.after(2 + pull * 2, () -> {
						Vec3 way = c.caster().position().subtract(target.position());
						if (target.isAlive() && way.length() > 3) {
							Vec3 step = way.normalize().scale(0.34);
							target.push(step.x, 0.07, step.z);
							target.syncVelocity = true;
						}
					});
				}
			}
		});
	}

	private static void basaltCrown(CastContext c) {
		Vec3 at = c.caster().position();
		c.show("basalt_crown", at, Vec3.ZERO);
		c.caster().addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 70, 2));
		for (int tick = 4; tick < 60; tick += 4) {
			c.after(tick, () -> c.near(at, 4.2).forEach(target -> {
				Vec3 away = target.position().subtract(at).multiply(1, 0, 1);
				away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
				target.push(away.x * 0.4, 0.05, away.z * 0.4);
				target.syncVelocity = true;
			}));
		}
		c.after(60, () -> c.burst(at.add(0, 1, 0), 10, 18, 1.1));
	}

	private static void cinderBloom(CastContext c) {
		Vec3 at = c.groundAim(24);
		c.show("cinder_bloom", at, Vec3.ZERO);
		for (int petal = 0; petal < 8; petal++) {
			double angle = petal * Math.TAU / 8 + 0.4;
			Vec3 blast = at.add(Math.cos(angle) * 3.8, 1.2, Math.sin(angle) * 3.8);
			c.after((int) Math.round((1.6 + petal * 0.13) * 20), () -> {
				c.burst(blast, 4.2, 4.5F, 0.35);
				c.near(blast, 4.2).forEach(target -> target.igniteForSeconds(4));
			});
		}
	}

	private static void moonfall(CastContext c) {
		Vec3 at = c.groundAim(36);
		c.show("moonfall", at, Vec3.ZERO);
		for (int tick = 10; tick < 54; tick += 4) {
			c.after(tick, () -> c.near(at, 9).forEach(target -> {
				Vec3 pull = at.subtract(target.position()).scale(0.05);
				target.push(pull.x, 0.02, pull.z);
				target.syncVelocity = true;
			}));
		}
		c.after(56, () -> c.burst(at, 11, 38, 1.5));
	}

	private static void lanternColossus(CastContext c) {
		Vec3 at = c.caster().position();
		Vec3 facing = c.flatLook();
		c.show("lantern_colossus", at, facing);
		c.caster().addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 2));
		c.caster().addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1));
		for (int slam = 0; slam < 5; slam++) {
			c.after(44 + slam * 28, () -> c.burst(at.add(facing.scale(5)), 10, 14, 0.9));
		}
	}
}
