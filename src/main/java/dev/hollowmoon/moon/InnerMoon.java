package dev.hollowmoon.moon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.Town;
import dev.hollowmoon.world.WorldSetup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The inside of the moon, and the fight that happens there. Everyone in the village may step into the shard while the fight lasts.
 * Whoever falls is thrown out alive with everything they carried, and cannot go back until it is decided.
 */
public final class InnerMoon {
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, HollowMoon.id("inner_moon"));
	/** The technique the beast leaves behind. */
	public static final String BREATH = "hollow_breath";
	/** Height people stand at. */
	public static final int FLOOR = 65;
	public static final int RADIUS = 46;
	public static final int PILLARS = 6;
	private static final double PILLAR_RING = 25;
	private static final Identifier LIGHT = HollowMoon.id("moon_gravity");
	private static final int STEP_IN = 30;
	private static final int BEFORE_IT_WAKES = 50;
	private static final int BEFORE_LEAVING = 160;
	private static final boolean[] STANDING = new boolean[PILLARS];
	private static final Set<UUID> ENTERING = new HashSet<>();
	private static final Set<UUID> INSIDE = new HashSet<>();
	private static final Set<UUID> FALLEN = new HashSet<>();
	private static final Set<UUID> FALLING = new HashSet<>();
	private static State state = State.QUIET;
	private static int clock;
	private static WakingMaw beast;

	/** QUIET: nobody is here. BUILDING: the first are on their way. WAITING: they stand in the dark. FIGHT and WON speak for themselves. */
	public enum State { QUIET, BUILDING, WAITING, FIGHT, WON }

	/** Where someone came from. Saved with the player, so nobody can be stranded in here. */
	public record Way(ResourceKey<Level> level, double x, double y, double z, float yaw) {
		private static final Codec<Way> CODEC = RecordCodecBuilder.create(i -> i.group(
			Level.RESOURCE_KEY_CODEC.fieldOf("level").forGetter(Way::level), Codec.DOUBLE.fieldOf("x").forGetter(Way::x), Codec.DOUBLE.fieldOf("y").forGetter(Way::y),
			Codec.DOUBLE.fieldOf("z").forGetter(Way::z), Codec.FLOAT.fieldOf("yaw").forGetter(Way::yaw)
		).apply(i, Way::new));
		static final AttachmentType<Way> TYPE = AttachmentRegistry.create(HollowMoon.id("way_home"), b -> b.persistent(CODEC));
	}

	private InnerMoon() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> reset());
		ServerTickEvents.END_SERVER_TICK.register(InnerMoon::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			INSIDE.remove(id);
			ENTERING.remove(id);
			FALLING.remove(id);
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !FALLING.contains(entity.getUUID()));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || !INSIDE.contains(player.getUUID()) || player.level().dimension() != KEY || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			fall(player);
			return false;
		});
		// The moon is not to be mined, and walls against the breath would spoil it.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, block, entity) -> level.dimension() != KEY || player.isCreative());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> forbidden(player, level, player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) -> forbidden(player, level, player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	private static boolean forbidden(Player player, Level level, ItemStack stack) {
		return level.dimension() == KEY && !player.isCreative() && (stack.getItem() instanceof BlockItem || stack.getItem() instanceof BucketItem);
	}

	private static void reset() {
		state = State.QUIET;
		clock = 0;
		beast = null;
		ENTERING.clear();
		INSIDE.clear();
		FALLEN.clear();
		FALLING.clear();
	}

	// Who is here

	public static State state() {
		return state;
	}

	public static WakingMaw beast() {
		return beast;
	}

	/** Everyone in here who can see and hear, watching or fighting. */
	public static List<ServerPlayer> everyone(ServerLevel level) {
		return List.copyOf(level.players());
	}

	/** Everyone it may attack. */
	public static List<ServerPlayer> fighters(ServerLevel level) {
		return level.players().stream().filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator() && !FALLING.contains(player.getUUID())).toList();
	}

	/** How many came in by the shard and are still on their feet. */
	public static int standing() {
		return INSIDE.size();
	}

	// Going in

	/** Someone puts a hand on the shard. The rank, the shard and the village are checked here. */
	public static boolean knock(ServerPlayer player) {
		ServerLevel level = player.level();
		if (!Rebuild.inVillage(level, player.blockPosition())) {
			return refuse(player, "The shard hangs over the lake in Tsukikage. Go there first.");
		}
		if (WorldSetup.stage(level) != Chapter.COMPLETE) {
			return refuse(player, "The shard is dark. Finish rebuilding the village first.");
		}
		if (!ShinobiData.of(player).rank().atLeast(Rank.SHADE)) {
			return refuse(player, "The shard stays cold under your hand. Come back as a Shade.");
		}
		return enter(player);
	}

	private static boolean refuse(ServerPlayer player, String why) {
		player.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.GRAY));
		return false;
	}

	/** Takes someone inside, whatever their rank. */
	public static boolean enter(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		UUID id = player.getUUID();
		if (server.getLevel(KEY) == null || !player.isAlive() || player.isSpectator() || Exam.sitting(player) || ENTERING.contains(id) || player.level().dimension() == KEY) {
			return false;
		}
		if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
			return refuse(player, "On Peaceful, it only sleeps.");
		}
		if (FALLEN.contains(id) || state == State.WON) {
			return refuse(player, "The shard is shut until this fight is decided.");
		}
		if (state == State.QUIET) {
			if (!BuildQueue.isIdle()) {
				return refuse(player, "The shard flickers. Wait until the builders are done.");
			}
			state = State.BUILDING;
			clock = 0;
			build(server.getLevel(KEY));
			for (ServerPlayer other : server.getPlayerList().getPlayers()) {
				if (other != player && Rebuild.inVillage(other.level(), other.blockPosition())) {
					other.sendSystemMessage(Component.literal(player.getName().getString() + " steps into the shard. Open the scroll and go to Village to follow.").withStyle(ChatFormatting.LIGHT_PURPLE));
				}
			}
		}
		ENTERING.add(id);
		Payloads.broadcast(player.level(), "moon_door", player.position(), Vec3.ZERO);
		return true;
	}

	private static void arrive(ServerPlayer player, ServerLevel moon) {
		player.stopRiding();
		player.setAttached(Way.TYPE, new Way(player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.getYRot()));
		int seat = INSIDE.size();
		INSIDE.add(player.getUUID());
		double a = Math.PI / 2 + (seat % 2 == 0 ? 1 : -1) * ((seat + 1) / 2) * 0.12;
		Vec3 at = new Vec3(0.5 + Math.cos(a) * 34, FLOOR, 0.5 + Math.sin(a) * 34);
		player.teleport(new TeleportTransition(moon, at, Vec3.ZERO, 180, -8, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		Payloads.broadcast(moon, "moon_door", at, Vec3.ZERO);
	}

	// Going home

	private static void home(ServerPlayer player) {
		Way way = player.getAttached(Way.TYPE);
		INSIDE.remove(player.getUUID());
		if (way == null) {
			return;
		}
		player.removeAttached(Way.TYPE);
		MinecraftServer server = player.level().getServer();
		ServerLevel level = server.getLevel(way.level);
		Vec3 at = new Vec3(way.x, way.y, way.z);
		if (level == null) {
			level = server.overworld();
			at = Vec3.atBottomCenterOf(level.getRespawnData().pos());
		}
		player.stopRiding();
		player.teleport(new TeleportTransition(level, at, Vec3.ZERO, way.yaw, 0, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		Payloads.broadcast(level, "moon_door", at, Vec3.ZERO);
	}

	/** Instead of dying, they are thrown out. */
	private static void fall(ServerPlayer player) {
		player.setHealth(player.getMaxHealth() * 0.5F);
		player.clearFire();
		FALLING.add(player.getUUID());
		FALLEN.add(player.getUUID());
		INSIDE.remove(player.getUUID());
		Payloads.broadcast(player.level(), "null_step", player.position(), player.getLookAngle());
		ServerScheduler.after(2, () -> {
			FALLING.remove(player.getUUID());
			if (!player.isRemoved()) {
				home(player);
				player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.5F));
				player.sendSystemMessage(Component.literal("The shard throws you out, bruised and breathing. You keep everything you carried.").withStyle(ChatFormatting.RED));
			}
		});
	}

	// The fight

	private static void tick(MinecraftServer server) {
		ServerLevel moon = server.getLevel(KEY);
		if (moon == null) {
			return;
		}
		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			boolean here = player.level() == moon;
			lighten(player, Attributes.GRAVITY, here, -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			lighten(player, Attributes.SAFE_FALL_DISTANCE, here, 30, AttributeModifier.Operation.ADD_VALUE);
			if (!here) {
				if (INSIDE.remove(player.getUUID()) && player.hasAttached(Way.TYPE)) {
					// Left some other way: a command, or death by one.
					player.removeAttached(Way.TYPE);
				}
				continue;
			}
			if (player.isAlive() && !FALLING.contains(player.getUUID()) && !INSIDE.contains(player.getUUID()) && player.hasAttached(Way.TYPE)) {
				// They were in here when the world was closed.
				home(player);
			} else if (player.getY() < FLOOR - 14 && !player.isSpectator()) {
				Vec3 back = new Vec3(player.getX() - 0.5, 0, player.getZ() - 0.5).normalize().scale(RADIUS - 8);
				player.teleport(new TeleportTransition(moon, new Vec3(back.x + 0.5, FLOOR + 1, back.z + 0.5), Vec3.ZERO, player.getYRot(), 0, TeleportTransition.DO_NOTHING));
				player.resetFallDistance();
				player.hurtServer(moon, moon.damageSources().magic(), 4);
				player.sendOverlayMessage(Component.literal("The dust carries you back.").withStyle(ChatFormatting.GRAY));
			}
		}
		if (state == State.QUIET) {
			return;
		}
		clock++;
		if (!ENTERING.isEmpty() && clock >= STEP_IN && state != State.BUILDING) {
			for (UUID id : List.copyOf(ENTERING)) {
				ServerPlayer player = server.getPlayerList().getPlayer(id);
				if (player != null && player.isAlive() && state != State.WON) {
					arrive(player, moon);
				}
			}
			ENTERING.clear();
		}
		switch (state) {
			case WAITING -> {
				if (INSIDE.isEmpty() && clock > STEP_IN + 5) {
					reset();
				} else if (clock == STEP_IN + BEFORE_IT_WAKES) {
					wake(moon);
				}
			}
			case FIGHT -> {
				if (INSIDE.isEmpty() || beast == null || beast.isRemoved()) {
					lose(server, moon);
				}
			}
			case WON -> {
				if (clock >= BEFORE_LEAVING) {
					moon.players().stream().filter(player -> player.hasAttached(Way.TYPE)).toList().forEach(InnerMoon::home);
					BlockPos village = WorldSetup.village(server.overworld());
					if (village != null) {
						Payloads.broadcast(server.overworld(), Town.of(server.overworld()) == Town.LARGE ? "shard_lit@2.8" : "shard_lit", Vec3.atCenterOf(village.above(Town.of(server.overworld()).shard)), Vec3.ZERO, 0, 300);
					}
					reset();
				}
			}
			default -> {
			}
		}
	}

	private static void lighten(ServerPlayer player, Holder<Attribute> what, boolean here, double amount, AttributeModifier.Operation how) {
		AttributeInstance attribute = player.getAttribute(what);
		if (attribute != null && attribute.hasModifier(LIGHT) != here) {
			if (here) {
				attribute.addTransientModifier(new AttributeModifier(LIGHT, amount, how));
			} else {
				attribute.removeModifier(LIGHT);
			}
		}
	}

	private static void wake(ServerLevel moon) {
		beast = ModEntities.WAKING_MAW.create(moon, EntitySpawnReason.TRIGGERED);
		if (beast == null) {
			return;
		}
		beast.snapTo(0.5, FLOOR + 58, 0.5, 0, 0);
		moon.addFreshEntity(beast);
		Payloads.broadcast(moon, "rift", new Vec3(0.5, FLOOR + 64, 0.5), Vec3.ZERO);
		state = State.FIGHT;
	}

	private static void lose(MinecraftServer server, ServerLevel moon) {
		if (beast != null) {
			beast.discard();
		}
		moon.players().stream().filter(player -> player.hasAttached(Way.TYPE)).toList().forEach(InnerMoon::home);
		for (UUID id : FALLEN) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				player.sendSystemMessage(Component.literal("Hollowmaw lies down again. It will be whole when you come back.").withStyle(ChatFormatting.GRAY));
			}
		}
		reset();
	}

	/** It is over, and everyone still standing has won. */
	public static void won(ServerLevel moon) {
		state = State.WON;
		clock = 0;
		for (UUID id : INSIDE) {
			ServerPlayer player = moon.getServer().getPlayerList().getPlayer(id);
			if (player == null) {
				continue;
			}
			ShinobiData data = ShinobiData.of(player);
			boolean first = data.masteryOf(ShinobiData.taught(JutsuRegistry.get(BREATH))) == 0;
			data.with(ShinobiData.taught(JutsuRegistry.get(BREATH)), 1).save(player);
			Lesson.HOLLOWMAW.done(player);
			player.heal(player.getMaxHealth());
			player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.MOONSTEEL, 4), Prediction.SERVER_ONLY);
			Payloads.send(player, new Payloads.Intro("Hollowmaw sleeps", first ? "It leaves you its breath" : "This time it chose to", 0xFFFFD27A));
			if (first) {
				player.sendSystemMessage(Component.literal("You have learned Hollow Breath.").withStyle(ChatFormatting.GOLD));
			}
		}
		for (UUID id : FALLEN) {
			ServerPlayer player = moon.getServer().getPlayerList().getPlayer(id);
			if (player != null) {
				player.sendSystemMessage(Component.literal("Your friends finished it. Hollowmaw sleeps. (+500 renown)").withStyle(ChatFormatting.GOLD));
				Progression.award(player, 500);
			}
		}
	}

	// The place

	public static Vec3 pillar(int i) {
		double a = i * Math.TAU / PILLARS;
		return new Vec3(0.5 + Math.cos(a) * PILLAR_RING, FLOOR, 0.5 + Math.sin(a) * PILLAR_RING);
	}

	public static boolean stands(int i) {
		return STANDING[i];
	}

	/** The standing pillar within reach of a point on the ground, or -1. */
	public static int pillarNear(Vec3 at, double reach) {
		for (int i = 0; i < PILLARS; i++) {
			if (STANDING[i] && pillar(i).subtract(at).horizontalDistance() < reach) {
				return i;
			}
		}
		return -1;
	}

	/** Whether stone stands between a point and someone's chest. */
	public static boolean covered(ServerLevel level, Vec3 from, LivingEntity who) {
		return level.clip(new ClipContext(from, who.position().add(0, who.getBbHeight() * 0.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() != HitResult.Type.MISS;
	}

	public static void breakPillar(ServerLevel level, int i) {
		if (STANDING[i]) {
			STANDING[i] = false;
			Payloads.broadcast(level, "maw_shatter", pillar(i), Vec3.ZERO);
			Arena.pillar(level, i, false);
		}
	}

	/** Puts back every pillar that has fallen, and moves people out of the way first. */
	public static void raisePillars(ServerLevel level) {
		for (int i = 0; i < PILLARS; i++) {
			if (STANDING[i]) {
				continue;
			}
			STANDING[i] = true;
			Vec3 at = pillar(i);
			for (LivingEntity who : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(4.5, 8, 4.5), who -> !(who instanceof WakingMaw))) {
				Vec3 to = at.add(new Vec3(0.5 - at.x, 0, 0.5 - at.z).normalize().scale(6));
				if (who instanceof ServerPlayer player) {
					player.connection.teleport(to.x, FLOOR, to.z, player.getYRot(), player.getXRot());
				} else {
					who.snapTo(to.x, FLOOR, to.z, who.getYRot(), 0);
				}
			}
			Payloads.broadcast(level, "raise", at, new Vec3(12, 0, 0));
			Arena.pillar(level, i, true);
		}
	}

	private static void build(ServerLevel moon) {
		List<Runnable> steps = new ArrayList<>(Arena.steps(moon));
		steps.forEach(BuildQueue::add);
		BuildQueue.add(() -> {
			java.util.Arrays.fill(STANDING, true);
			state = State.WAITING;
			clock = Math.min(clock, STEP_IN);
		});
	}
}
