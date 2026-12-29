package dev.hollowmoon.test;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Shared helpers for the in-game tests. */
final class TestKit {
	/** True when the whole test was asked for, or this part of it (tools/test.sh Test:part). */
	static boolean runs(String part) {
		String asked = System.getenv("HM_SEED");
		return asked == null || asked.isBlank() || asked.equals(part);
	}


	private TestKit() {
	}

	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	static <T> T ask(TestServerContext server, Function<ServerPlayer, T> question) {
		return server.computeOnServer(s -> question.apply(player(s)));
	}

	static Result cast(TestServerContext server, String id) {
		return ask(server, p -> JutsuCaster.tryCast(p, id));
	}

	static void ready(TestServerContext server, int xp) {
		server.runOnServer(s -> {
			ShinobiData data = ShinobiData.of(player(s)).withXp(xp);
			data.withChakra(data.maxChakra()).save(player(s));
		});
	}

	static LivingEntity foe(ServerPlayer player) {
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof Enemy && e.isAlive())
			.stream().findFirst().orElseThrow(() -> new AssertionError("No enemy nearby"));
	}

	static float foeHealth(TestServerContext server) {
		return ask(server, p -> foe(p).getHealth());
	}

	static void check(boolean passed, String what) {
		if (!passed) {
			throw new AssertionError("Failed: " + what);
		}
		System.out.println("[HM-TEST] passed: " + what);
	}
}
