package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Rebuild;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class Resident extends PathfinderMob {
	private boolean trapped;
	private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(Resident.class, EntityDataSerializers.STRING);

	public Resident(EntityType<? extends Resident> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ROLE, Role.WEAVER.name());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 0.6));
		goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 7));
		goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.5));
		goalSelector.addGoal(4, new RandomLookAroundGoal(this));
	}

	/** Whether they are still pinned under a fallen house. */
	public boolean trapped() {
		return trapped;
	}

	public void setTrapped(boolean value) {
		trapped = value;
		setNoAi(value);
		setGlowingTag(value);
	}

	public Role role() {
		return Role.byName(entityData.get(ROLE));
	}

	public void setRole(Role role) {
		entityData.set(ROLE, role.name());
		setCustomName(Component.literal(role.title));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("Role", role().name());
		output.putBoolean("Trapped", trapped);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setRole(Role.byName(input.getStringOr("Role", Role.WEAVER.name())));
		trapped = input.getBooleanOr("Trapped", false);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (trapped && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) {
			setTrapped(false);
			server.sendSystemMessage(Component.literal(role().title + ": \"I heard you digging. I heard you the whole time.\"").withStyle(net.minecraft.ChatFormatting.AQUA));
			Payloads.broadcast(server.level(), "raise", position(), new net.minecraft.world.phys.Vec3(3, 0, 0));
			Rebuild.advance(server, Chapter.Kind.FIND, 1);
			return InteractionResult.SUCCESS;
		}
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) {
			Lesson.TALK.done(server);
		}
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && ServerPlayNetworking.canSend(server, Payloads.Talk.TYPE)) {
			getNavigation().stop();
			getLookControl().setLookAt(player);
			ServerPlayNetworking.send(server, new Payloads.Talk(role().name(), getRandom().nextInt(role().lines.size())));
		}
		return hand == InteractionHand.MAIN_HAND ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/** The village protects its own: only the void or an operator can remove a resident. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, damage);
	}

	/** Runs a service only if someone who offers it is really standing nearby. */
	public static boolean serve(ServerPlayer player, String wanted) {
		boolean offered = !player.level().getEntitiesOfClass(Resident.class, player.getBoundingBox().inflate(8),
			resident -> resident.role().service.name().equals(wanted)).isEmpty();
		if (!offered) {
			return false;
		}
		if (wanted.equals(Role.Service.HEAL.name())) {
			player.heal(player.getMaxHealth());
			player.clearFire();
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
			return true;
		}
		if (wanted.equals(Role.Service.FOOD.name())) {
			player.getFoodData().eat(14, 0.9F);
			player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 0));
			return true;
		}
		if (wanted.equals(Role.Service.SQUAD.name())) {
			return Squad.speak(player);
		}
		if (wanted.equals(Role.Service.EXAM.name())) {
			return Exam.begin(player);
		}
		return wanted.equals(Role.Service.SEAL.name()) && ModEntities.breakSeal(player);
	}
}
