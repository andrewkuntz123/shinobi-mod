package dev.hollowmoon;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.combat.Guard;
import dev.hollowmoon.combat.Melee;
import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.movement.LogSwap;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.world.Hunt;
import dev.hollowmoon.story.Attack;
import dev.hollowmoon.command.ShinobiCommand;
import dev.hollowmoon.world.Raid;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.WorldEvents;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HollowMoon implements ModInitializer {
	public static final String MOD_ID = "hollowmoon";
	public static final Logger LOGGER = LoggerFactory.getLogger("Hollow Moon");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ShinobiData.init();
		MissionLog.init();
		Payloads.init();
		ServerScheduler.init();
		JutsuRegistry.init();
		JutsuCaster.init();
		Progression.init();
		LogSwap.init();
		Guard.init();
		Stride.init();
		Vessel.init();
		Squad.init();
		Exam.init();
		Melee.init();
		ModItems.init();
		ModEntities.init();
		WorldSetup.init();
		WorldEvents.init();
		Hunt.init();
		Raid.init();
		Rebuild.init();
		Attack.init();
		InnerMoon.init();
		ShinobiCommand.init();
		LOGGER.info("Hollow Moon is rising with {} techniques", JutsuRegistry.all().size());
	}
}
