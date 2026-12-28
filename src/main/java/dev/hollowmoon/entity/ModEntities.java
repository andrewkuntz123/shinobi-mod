package dev.hollowmoon.entity;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.world.Tsukikage;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

public final class ModEntities {
	public static final EntityType<Resident> RESIDENT = register("resident", EntityType.Builder.of(Resident::new, MobCategory.MISC).sized(0.6F, 1.9F).clientTrackingRange(8));
	public static final EntityType<AshenRogue> ASHEN_ROGUE = register("ashen_rogue", EntityType.Builder.of(AshenRogue::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(8));
	public static final EntityType<GlassStag> GLASS_STAG = register("glass_stag", EntityType.Builder.of(GlassStag::new, MobCategory.MONSTER).sized(1.9F, 3.4F).fireImmune().clientTrackingRange(10));

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowMoon.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(RESIDENT, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.3));
		FabricDefaultAttributeRegistry.register(ASHEN_ROGUE, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34)
			.add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 28));
		FabricDefaultAttributeRegistry.register(GLASS_STAG, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 320).add(Attributes.ARMOR, 6)
			.add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.FOLLOW_RANGE, 48)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.STEP_HEIGHT, 1.2));
	}

	/** Moves the residents in once the village stands. */
	public static void populate(ServerLevel level, BlockPos center) {
		settle(level, center, Role.ISHE, 0, -42);
		settle(level, center, Role.TOMA, 47, 5);
		settle(level, center, Role.QUILL, 21, 21);
		settle(level, center, Role.BRAM, 20, -18);
		settle(level, center, Role.VESPER, 2, 56);
		settle(level, center, Role.NETTLE, -20, -20);
		Role[] folk = {Role.WEAVER, Role.MASON, Role.GARDENER};
		for (int i = 0; i < 12; i++) {
			double a = i * Math.TAU / 12 + 0.26;
			double r = i % 3 == 2 ? 36 : 20;
			settle(level, center, folk[i % 3], (int) (Math.cos(a) * r), (int) (Math.sin(a) * r));
		}
	}

	private static void settle(ServerLevel level, BlockPos center, Role role, int dx, int dz) {
		BlockPos home = center.offset(dx, Tsukikage.terrace(Math.hypot(dx, dz)) + 1, dz);
		Resident resident = RESIDENT.create(level, EntitySpawnReason.STRUCTURE);
		if (resident == null) {
			HollowMoon.LOGGER.warn("Could not settle {}", role.title);
			return;
		}
		resident.setRole(role);
		resident.snapTo(home, level.getRandom().nextFloat() * 360, 0);
		resident.setHomeTo(home, role.ordinal() < Role.WEAVER.ordinal() ? 4 : 14);
		level.addFreshEntity(resident);
	}
}
