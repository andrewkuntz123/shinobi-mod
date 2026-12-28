package dev.hollowmoon.client.fx;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.hollowmoon.client.fx.effect.*;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** /hmfx &lt;name&gt; plays an effect locally, with no gameplay, so visuals can be reviewed. */
public final class FxPreviewCommand {
	private static final List<String> NAMES = List.of("moonfall", "thornbolt", "cinder_bloom", "crescent_gale", "lantern_colossus");

	private FxPreviewCommand() {
	}

	public static void init() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
			ClientCommands.literal("hmfx").then(ClientCommands.argument("effect", StringArgumentType.word())
				.suggests((context, builder) -> {
					NAMES.forEach(builder::suggest);
					return builder.buildFuture();
				})
				.executes(context -> play(StringArgumentType.getString(context, "effect"))))));
	}

	public static int play(String name) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return 0;
		}
		Vec3 look = client.player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
		Vec3 feet = client.player.position();
		Vec3 eye = client.player.getEyePosition();
		long seed = System.nanoTime();
		FxEffect effect = switch (name) {
			case "moonfall" -> new Moonfall(feet.add(flat.scale(16)), seed);
			case "thornbolt" -> new Thornbolt(eye.add(flat.scale(1.5)), eye.add(flat.scale(16)), seed);
			case "cinder_bloom" -> new CinderBloom(feet.add(flat.scale(12)), seed);
			case "crescent_gale" -> new CrescentGale(eye.add(flat.scale(2)), flat, seed);
			case "lantern_colossus" -> new LanternColossus(feet.add(flat.scale(20)), flat.scale(-1), seed);
			default -> null;
		};
		if (effect == null) {
			return 0;
		}
		FxEngine.play(effect);
		return 1;
	}
}
