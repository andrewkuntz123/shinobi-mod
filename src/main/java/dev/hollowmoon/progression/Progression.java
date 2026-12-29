package dev.hollowmoon.progression;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.entity.Beast;
import dev.hollowmoon.mission.Mission;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Rebuild;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;

public final class Progression {
	private static final int REGEN_INTERVAL = 5;

	private Progression() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % REGEN_INTERVAL == 0) {
				server.getPlayerList().getPlayers().forEach(Progression::regenerate);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ServerPlayer player = source.getEntity() instanceof Beast beast ? beast.owner() : source.getEntity() instanceof ServerPlayer direct ? direct : null;
			if (entity instanceof Enemy && player != null) {
				PhaseEyes.grow(player, 2);
				MissionLog.advance(player, Mission.Goal.SLAY, 1);
				Rebuild.advance(player, Chapter.Kind.SLAY, 1);
				award(player, 5 + Math.round(entity.getMaxHealth() / 4));
			}
		});
	}

	private static void regenerate(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (player.isAlive() && !PhaseEyes.isOpen(player) && !Stride.pays(player) && data.chakra() < data.maxChakra()) {
			float rate = player.isCrouching() && player.onGround() ? 3.5F : 1.1F;
			data.withChakra(data.chakra() + rate).save(player);
			if (rate > 2 && data.chakra() + 20 < data.maxChakra()) {
				Lesson.REST.done(player);
			}
		}
	}

	public static void award(ServerPlayer player, int xp) {
		ShinobiData before = ShinobiData.of(player);
		ShinobiData after = before.withXp(before.xp() + xp);
		if (after.rank() != before.rank()) {
			after = after.withChakra(after.maxChakra());
			player.sendSystemMessage(Component.literal("You have risen to the rank of " + after.rank().title + ".").withStyle(ChatFormatting.GOLD));
		}
		after.save(player);
		if (after.rank() != before.rank()) {
			Lesson.RANK.done(player);
		}
	}
}
