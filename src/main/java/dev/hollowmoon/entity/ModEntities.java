package dev.hollowmoon.entity;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.Town;
import dev.hollowmoon.world.WorldSetup;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;

public final class ModEntities {
	public static final EntityType<Resident> RESIDENT = register("resident", EntityType.Builder.of(Resident::new, MobCategory.MISC).sized(0.6F, 1.9F).clientTrackingRange(8));
	public static final EntityType<AshenRogue> ASHEN_ROGUE = register("ashen_rogue", EntityType.Builder.of(AshenRogue::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(8));
	public static final EntityType<GlassStag> GLASS_STAG = register("glass_stag", EntityType.Builder.of(GlassStag::new, MobCategory.MONSTER).sized(1.9F, 3.4F).fireImmune().clientTrackingRange(10));
	public static final EntityType<DrownedBell> DROWNED_BELL = register("drowned_bell", EntityType.Builder.of(DrownedBell::new, MobCategory.MONSTER).sized(2.8F, 4.3F).fireImmune().clientTrackingRange(10));
	public static final EntityType<RegentNull> REGENT_NULL = register("regent_null", EntityType.Builder.of(RegentNull::new, MobCategory.MONSTER).sized(0.9F, 3.0F).fireImmune().clientTrackingRange(10));
	public static final EntityType<GatePangolin> GATE_PANGOLIN = register("gate_pangolin", EntityType.Builder.of(GatePangolin::new, MobCategory.MISC).sized(2.4F, 2.6F).fireImmune().noSave().clientTrackingRange(10));
	public static final EntityType<LanternMoth> LANTERN_MOTH = register("lantern_moth", EntityType.Builder.of(LanternMoth::new, MobCategory.MISC).sized(2.0F, 1.6F).fireImmune().noSave().clientTrackingRange(10));
	public static final EntityType<RivalShinobi> RIVAL = register("rival_shinobi", EntityType.Builder.of(RivalShinobi::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(8));
	public static final EntityType<Squadmate> SQUADMATE = register("squadmate", EntityType.Builder.of(Squadmate::new, MobCategory.MISC).sized(0.6F, 1.9F).noSave().clientTrackingRange(8));
	public static final EntityType<SwapLog> SWAP_LOG = register("swap_log", EntityType.Builder.of(SwapLog::new, MobCategory.MISC).sized(0.6F, 1.4F).fireImmune().noSave().clientTrackingRange(6));
	public static final EntityType<ThrownTool> THROWN_TOOL = register("thrown_tool", EntityType.Builder.<ThrownTool>of(ThrownTool::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(4).updateInterval(10));

	public static final EntityType<Hollowmaw> HOLLOWMAW = register("hollowmaw", EntityType.Builder.of(Hollowmaw::new, MobCategory.MISC).sized(18F, 24F).fireImmune().noSave().noSummon().clientTrackingRange(16).updateInterval(1));

	public static final EntityType<WakingMaw> WAKING_MAW = register("waking_maw", EntityType.Builder.of(WakingMaw::new, MobCategory.MONSTER).sized(11F, 17F).fireImmune().noSave().noSummon().clientTrackingRange(16).updateInterval(1));
	public static final EntityType<MawLimb> MAW_LIMB = register("maw_limb", EntityType.Builder.of(MawLimb::new, MobCategory.MISC).sized(2.4F, 3.6F).fireImmune().noSave().noSummon().clientTrackingRange(12));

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
		FabricDefaultAttributeRegistry.register(RIVAL, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40)
			.add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1));
		FabricDefaultAttributeRegistry.register(SQUADMATE, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 8)
			.add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.1));
		FabricDefaultAttributeRegistry.register(HOLLOWMAW, Mob.createMobAttributes());
		FabricDefaultAttributeRegistry.register(WAKING_MAW, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.ARMOR, 8)
			.add(Attributes.FOLLOW_RANGE, 128).add(Attributes.KNOCKBACK_RESISTANCE, 1));
		FabricDefaultAttributeRegistry.register(MAW_LIMB, Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1));
		FabricDefaultAttributeRegistry.register(SWAP_LOG, Mob.createMobAttributes());
		FabricDefaultAttributeRegistry.register(GLASS_STAG, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 320).add(Attributes.ARMOR, 6)
			.add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.FOLLOW_RANGE, 48)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.STEP_HEIGHT, 1.2));
		FabricDefaultAttributeRegistry.register(DROWNED_BELL, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 380).add(Attributes.ARMOR, 10)
			.add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1));
		FabricDefaultAttributeRegistry.register(REGENT_NULL, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 600).add(Attributes.ARMOR, 8)
			.add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.FOLLOW_RANGE, 64)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.95).add(Attributes.STEP_HEIGHT, 1.2));
		FabricDefaultAttributeRegistry.register(GATE_PANGOLIN, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 140).add(Attributes.ARMOR, 14)
			.add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.FOLLOW_RANGE, 32)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.6));
		FabricDefaultAttributeRegistry.register(LANTERN_MOTH, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.ARMOR, 4)
			.add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32));
	}

	/** The beast named in a contract. */
	public static EntityType<? extends Beast> beast(String contract) {
		return contract.equals("lantern_moth") ? LANTERN_MOTH : GATE_PANGOLIN;
	}

	/** Calls the last fight: in the village's proving grounds if there is a village, otherwise in front of the player. */
	public static boolean breakSeal(ServerPlayer player) {
		ServerLevel level = player.level();
		if (!ShinobiData.of(player).rank().atLeast(Rank.SHADE)) {
			player.sendSystemMessage(Component.literal("Old Nettle closes the book. \"Come back when they call you Shade.\"").withStyle(ChatFormatting.GRAY));
			return false;
		}
		BlockPos village = WorldSetup.village(level);
		boolean near = village != null && Town.of(level).holds(village, player.blockPosition(), 50);
		BlockPos at = near ? village.offset(Town.of(level).arena) : player.blockPosition().relative(player.getDirection(), 12);
		if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getEntitiesOfClass(RegentNull.class, new AABB(at).inflate(160)).isEmpty()) {
			player.sendSystemMessage(Component.literal("The name is already open.").withStyle(ChatFormatting.GRAY));
			return false;
		}
		if (REGENT_NULL.spawn(level, at, EntitySpawnReason.TRIGGERED) == null) {
			return false;
		}
		player.sendSystemMessage(Component.literal(near ? "Old Nettle reads one name aloud. Something answers from the proving grounds, west of the lake." : "A name is read aloud. Something answers.").withStyle(ChatFormatting.DARK_PURPLE));
		return true;
	}

	/** Moves the residents in once the village stands. */
	public static void populate(ServerLevel level, BlockPos center) {
		for (Role role : new Role[] {Role.ISHE, Role.TOMA, Role.QUILL, Role.BRAM, Role.VESPER, Role.NETTLE}) {
			settle(level, center, role);
		}
		settleSchool(level, center);
		settleFolk(level, center, 0, WorldSetup.large(level) ? Plan.FOLK : 12);
	}

	/** The people who keep the village running, by number. */
	public static void settleFolk(ServerLevel level, BlockPos center, int from, int to) {
		boolean large = WorldSetup.large(level);
		Role[] folk = {Role.WEAVER, Role.MASON, Role.GARDENER, Role.LAMPLIGHTER, Role.CARPENTER, Role.FISHER, Role.TEAKEEPER};
		for (int i = from; i < to; i++) {
			if (large) {
				int[] at = Plan.folk(i);
				settle(level, center, folk[i % folk.length], at[0], at[1]);
				continue;
			}
			double a = i * Math.TAU / 12 + 0.26;
			double r = i % 3 == 2 ? 36 : 20;
			settle(level, center, folk[i % 3], (int) (Math.cos(a) * r), (int) (Math.sin(a) * r));
		}
	}

	/** Puts a named resident at their usual place. */
	public static void settle(ServerLevel level, BlockPos center, Role role) {
		int reach = Town.of(level).radius;
		if (!level.getEntitiesOfClass(Resident.class, new AABB(center).inflate(reach, 110, reach), resident -> resident.role() == role).isEmpty()) {
			// There is only one of each of them.
			return;
		}
		int[] at = WorldSetup.large(level) ? switch (role) {
			case ISHE -> new int[] {0, -111};
			case TOMA -> new int[] {122, 6};
			case QUILL -> new int[] {37, 56};
			case BRAM -> new int[] {62, -27};
			case VESPER -> new int[] {3, 150};
			case NETTLE -> new int[] {-43, -52};
			case SORREL -> new int[] {118, -8};
			default -> new int[] {-109, 3};
		} : switch (role) {
			case ISHE -> new int[] {0, -42};
			case TOMA -> new int[] {47, 5};
			case QUILL -> new int[] {21, 21};
			case BRAM -> new int[] {20, -18};
			case VESPER -> new int[] {2, 56};
			case NETTLE -> new int[] {-20, -20};
			case SORREL -> new int[] {44, -6};
			default -> new int[] {-46, 3};
		};
		settle(level, center, role, at[0], at[1]);
	}

	/** After the attack only the survivors stay, each in a cleared spot. */
	public static void scatter(ServerLevel level, BlockPos center) {
		clear(level, center);
		Rebuild.SURVIVORS.forEach(role -> settle(level, center, role));
	}

	public static void clear(ServerLevel level, BlockPos center) {
		int reach = Town.of(level).radius + 20;
		List.copyOf(level.getEntitiesOfClass(Resident.class, new AABB(center).inflate(reach, 110, reach))).forEach(Resident::discard);
	}

	/** Someone pinned under a fallen house, waiting to be found. */
	public static void trap(ServerLevel level, BlockPos at, Role role) {
		Resident resident = RESIDENT.create(level, EntitySpawnReason.STRUCTURE);
		if (resident != null) {
			Rebuild.pocket(level, at);
			resident.setRole(role);
			resident.snapTo(at, level.getRandom().nextFloat() * 360, 0);
			resident.setHomeTo(at, 14);
			resident.setTrapped(true);
			level.addFreshEntity(resident);
		}
	}

	/** The captain and the examiner, who came later than the rest. */
	public static void settleSchool(ServerLevel level, BlockPos center) {
		settle(level, center, Role.SORREL);
		settle(level, center, Role.ODALYS);
	}

	private static void settle(ServerLevel level, BlockPos center, Role role, int dx, int dz) {
		BlockPos home = center.offset(dx, Town.of(level).surface(dx, dz) + 1, dz);
		Resident resident = RESIDENT.create(level, EntitySpawnReason.STRUCTURE);
		if (resident == null) {
			HollowMoon.LOGGER.warn("Could not settle {}", role.title);
			return;
		}
		Rebuild.pocket(level, home);
		resident.setRole(role);
		resident.snapTo(home, level.getRandom().nextFloat() * 360, 0);
		resident.setHomeTo(home, role.ordinal() < Role.WEAVER.ordinal() ? 4 : 14);
		level.addFreshEntity(resident);
	}
}
