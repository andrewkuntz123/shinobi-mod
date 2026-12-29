package dev.hollowmoon.combat;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.CastContext;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Four charged hits in a row end in a launcher. Bare hands hit harder with rank. */
public final class Melee {
	private static final int CHAIN_TICKS = 30;
	private static final Map<UUID, Chain> CHAINS = new HashMap<>();

	private record Chain(int hits, long at) {
	}

	private Melee() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CHAINS.remove(handler.player.getUUID()));
		AttackEntityCallback.EVENT.register((attacker, world, hand, entity, hit) -> {
			if (world instanceof ServerLevel level && attacker instanceof ServerPlayer player && !player.isSpectator()
				&& entity instanceof LivingEntity target && target.isAlive()
				&& !(target instanceof Player other && !player.canHarmPlayer(other)) && player.getAttackStrengthScale(0.5F) > 0.7F) {
				strike(level, player, target);
			}
			return InteractionResult.PASS;
		});
	}

	private static void strike(ServerLevel level, ServerPlayer player, LivingEntity target) {
		long now = level.getServer().getTickCount();
		Chain last = CHAINS.get(player.getUUID());
		int hits = last != null && now - last.at <= CHAIN_TICKS && last.hits < 4 ? last.hits + 1 : 1;
		CHAINS.put(player.getUUID(), new Chain(hits, now));
		int rank = ShinobiData.of(player).rank().ordinal();
		boolean finisher = hits == 4;
		float bonus = (player.getMainHandItem().isEmpty() ? 1.5F + rank : 0) + (finisher ? 4 + rank * 1.5F : 0);
		Vec3 look = player.getLookAngle();
		Payloads.broadcast(level, finisher ? "finisher" : "slash_" + hits, target.getBoundingBox().getCenter(), look);
		if (finisher) {
			dev.hollowmoon.tutorial.Lesson.COMBO.done(player);
		}
		if (finisher && player.getMainHandItem().is(ModItems.CRESCENT_BLADE)) {
			// The blade finishes with a free, weaker Crescent Gale.
			JutsuRegistry.get("crescent_gale").behavior().cast(new CastContext(level, player, 0.5F + rank * 0.1F));
		}
		// One tick later, so the ordinary hit lands first and this adds to it.
		ServerScheduler.after(1, () -> {
			if (bonus > 0 && target.isAlive() && !player.isRemoved()) {
				target.damageCooldownTime = 0;
				target.hurtServer(level, level.damageSources().playerAttack(player), bonus);
			}
			if (finisher && target.isAlive()) {
				target.push(look.x * 0.5, 0.75, look.z * 0.5);
				target.syncVelocity = true;
			}
		});
	}
}
