package dev.hollowmoon.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Runs everything, or only the class named in the HM_TEST environment variable. */
public final class TestSuite implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String only = System.getenv("HM_TEST");
		for (FabricClientGameTest test : new FabricClientGameTest[] {new CombatTest(), new TechniqueTest(), new DuelTest(), new BossTest(), new LegacyTest(), new ToolsTest(), new SaveTest(), new UpgradeTest(), new PartyTest(), new WildsTest(), new ProgressTest(), new VillageTest(), new PeopleTest(), new SurvivalWorldTest(), new EffectGalleryTest(), new StrideTest(), new OwlTest(), new RivalTest(), new SquadTest(), new GrandGalleryTest(), new RuinTest(), new AttackTest(), new MawTest(), new StoryTest(), new LearnTest(), new MoonTest()}) {
			if (only == null || only.isBlank() || test.getClass().getSimpleName().equals(only)) {
				test.runTest(context);
			}
		}
	}
}
