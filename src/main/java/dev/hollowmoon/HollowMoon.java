package dev.hollowmoon;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HollowMoon implements ModInitializer {
	public static final String MOD_ID = "hollowmoon";
	public static final Logger LOGGER = LoggerFactory.getLogger("Hollow Moon");

	@Override
	public void onInitialize() {
		LOGGER.info("Hollow Moon is rising");
	}
}
