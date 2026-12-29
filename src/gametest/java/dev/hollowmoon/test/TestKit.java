package dev.hollowmoon.test;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.Tsukikage;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

	/** Everyone who lives in the village, with all of it held loaded while they are counted. */
	static int villagers(ClientGameTestContext context, TestServerContext server, BlockPos center, int expected) {
		server.runOnServer(s -> Tsukikage.hold(s.overworld(), center));
		context.waitTicks(2);
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		int count = 0;
		// People are loaded a little after the ground they stand on.
		for (int i = 0; i < 20 && count < expected; i++) {
			context.waitTicks(10);
			count = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, AABB.ofSize(Vec3.atCenterOf(center), 440, 200, 440)).size());
		}
		if (count != expected) {
			System.out.println("[HM-TEST] here instead of " + expected + ": " + server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, AABB.ofSize(Vec3.atCenterOf(center), 440, 200, 440)).stream()
				.map(r -> r.role() + " at " + r.blockPosition().subtract(center).toShortString()).toList()));
		}
		server.runOnServer(s -> Tsukikage.release(s.overworld(), center));
		return count;
	}
}
