package dev.hollowmoon.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.hollowmoon.HollowMoon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Client graphics options, stored in config/hollowmoon-visuals.json. */
public final class VisualConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static VisualConfig current = new VisualConfig();

	/** How far away techniques are drawn, in blocks (32 to 256). */
	public int effectDistance = 160;
	/** Most techniques drawn at once (8 to 256). The oldest is dropped first. */
	public int maxEffects = 96;
	/** 0 turns screen shake off, 1 is the intended strength, 2 is the most. */
	public double screenShake = 1.0;

	public static VisualConfig get() {
		return current;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("hollowmoon-visuals.json");
		try {
			if (Files.exists(file)) {
				VisualConfig read = GSON.fromJson(Files.readString(file), VisualConfig.class);
				current = read == null ? new VisualConfig() : read;
			}
			current.effectDistance = Math.clamp(current.effectDistance, 32, 256);
			current.maxEffects = Math.clamp(current.maxEffects, 8, 256);
			current.screenShake = Double.isFinite(current.screenShake) ? Math.clamp(current.screenShake, 0.0, 2.0) : 1.0;
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(current));
		} catch (IOException | JsonParseException e) {
			current = new VisualConfig();
			HollowMoon.LOGGER.warn("Could not read {}; using default visuals", file, e);
		}
	}
}
