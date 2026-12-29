package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.entity.Squadmate;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Finger;
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.WorldSetup;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Leaves a world and opens it again. Progress, village and residents must all still be there, once. */
public final class SaveTest implements FabricClientGameTest {
	private record Snapshot(ShinobiData data, String mission, BlockPos village, List<String> people) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		Snapshot before;
		// Everyone in the village has to be near enough to be counted.
		context.runOnClient(client -> client.options.renderDistance().set(18));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("execute as @a at @s run tsukikage build");
			server.waitFor(s -> BuildQueue.isIdle(), 4000);
			ready(server, 500);
			check(ask(server, p -> Bloodline.join(p, "ASAGIRI")), "join a clan before saving");
			cast(server, "crescent_gale");
			server.runOnServer(s -> MissionLog.accept(player(s), "first_forms"));
			context.waitTicks(10);
			check(ask(server, p -> JutsuCaster.tryCast(p, "thornbolt")) == JutsuCaster.Result.CAST, "a second technique follows the first");
			context.waitTicks(100);
			server.runOnServer(s -> {
				Vessel.bind(player(s));
				ShinobiData.of(player(s)).practised(Squad.KEY).practised(Finger.CINDER.key()).save(player(s));
			});
			context.waitTicks(40);
			before = server.computeOnServer(SaveTest::snapshot);
			check(before.people.size() == 8 + Plan.FOLK, "72 residents before saving: " + before.people.size());
			check(server.computeOnServer(s -> {
				BlockPos center = WorldSetup.village(s.overworld());
				for (BlockPos at : BlockPos.betweenClosed(center.offset(-33, 0, -33), center.offset(33, 0, 33))) {
					boolean floor = false;
					for (int y = s.overworld().getMinY(); y <= center.getY(); y++) {
						floor |= s.overworld().getBlockState(at.atY(y)).isSolid();
					}
					if (!floor) {
						return false;
					}
				}
				return true;
			}), "the lake has a floor everywhere, even in a thin flat world");
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(60);
			Snapshot after = server.computeOnServer(SaveTest::snapshot);
			check(after.data.clan() == Clan.ASAGIRI && after.data.xp() == before.data.xp(), "clan and renown survive a reload");
			check(after.data.masteryOf("crescent_gale") == 1 && after.data.masteryOf("thornbolt") == 1, "mastery survives a reload");
			check(ask(server, Vessel::bound) && ask(server, Squad::has) && Finger.CINDER.caught(after.data), "the owl, the squad and the hunt survive a reload");
			check(ask(server, p -> p.level().getEntitiesOfClass(Squadmate.class, p.getBoundingBox().inflate(40), Squadmate::isAlive).size()) == 2, "exactly two teammates return");
			check(after.mission.equals("first_forms 1"), "mission progress survives a reload: " + after.mission);
			check(after.village.equals(before.village) && BuildQueue.isIdle(), "village is remembered and not built twice");
			check(after.people.equals(before.people), "the same residents are still there, with their roles");
			check(ask(server, p -> p.level().getEntitiesOfClass(Resident.class, p.getBoundingBox().inflate(260), r -> r.hasHome()).size()) == 8 + Plan.FOLK, "residents remember their homes");
			check(context.computeOnClient(c -> ShinobiData.of(c.player).clan()) == Clan.ASAGIRI, "client sees saved progress");
		}
	}

	private static Snapshot snapshot(MinecraftServer server) {
		BlockPos village = WorldSetup.village(server.overworld());
		List<String> people = server.overworld().getEntitiesOfClass(Resident.class, AABB.ofSize(Vec3.atCenterOf(village), 440, 160, 440)).stream()
			.map(Resident::role).map(Role::name).sorted().toList();
		MissionLog log = MissionLog.of(player(server));
		return new Snapshot(ShinobiData.of(player(server)), log.active() + " " + log.progress(), village, people);
	}
}
