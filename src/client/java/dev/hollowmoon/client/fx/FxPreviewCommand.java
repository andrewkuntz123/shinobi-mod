package dev.hollowmoon.client.fx;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** /hmfx &lt;name&gt; plays an effect locally, with no gameplay, so visuals can be reviewed. */
public final class FxPreviewCommand {
	private static final List<String> NAMES = List.of("moonfall", "thornbolt", "cinder_bloom", "crescent_gale", "lantern_colossus", "coilwave", "basalt_crown", "ink_doubles", "finisher", "afterimage", "guard_break", "eclipse", "toll", "undertow", "ink_cloud", "eyes_1", "eyes_2", "eyes_3", "eyes_4", "standstill", "beast_call", "contract", "moth_dust", "clash", "clash_end");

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
		boolean played = switch (name) {
			case "moonfall" -> FxFactory.play(name, feet.add(flat.scale(16)), flat, seed);
			case "thornbolt" -> FxFactory.play(name, eye.add(flat.scale(1.5)), eye.add(flat.scale(16)), seed);
			case "cinder_bloom" -> FxFactory.play(name, feet.add(flat.scale(12)), flat, seed);
			case "crescent_gale" -> FxFactory.play(name, eye.add(flat.scale(2)), flat, seed);
			case "lantern_colossus" -> FxFactory.play(name, feet.add(flat.scale(20)), flat.scale(-1), seed);
			case "coilwave" -> FxFactory.play(name, eye.add(flat.scale(1.5)), eye.add(flat.scale(12)), seed);
			case "basalt_crown", "ink_doubles" -> FxFactory.play(name, feet.add(flat.scale(9)), flat, seed);
			case "finisher", "afterimage", "guard_break" -> FxFactory.play(name, feet.add(flat.scale(4)).add(0, name.equals("afterimage") ? 0 : 1, 0), flat, seed);
			case "eclipse", "toll", "undertow" -> FxFactory.play(name, feet.add(flat.scale(17)), new Vec3(name.equals("eclipse") ? 9 : 13, 0, 0), seed);
			case "ink_cloud" -> FxFactory.play(name, feet.add(flat.scale(9)), flat, seed);
			case "eyes_1", "eyes_2", "eyes_3", "eyes_4" -> FxFactory.play(name, feet.add(flat.scale(6)), flat.scale(-1), seed);
			case "standstill" -> FxFactory.play(name, eye.add(flat.scale(1)), flat, seed);
			case "beast_call", "contract" -> FxFactory.play(name, feet.add(flat.scale(name.equals("contract") ? 5 : 11)), flat, seed);
			case "moth_dust" -> FxFactory.play(name, feet.add(flat.scale(9)).add(0, 5, 0), feet.add(flat.scale(9)), seed);
			case "clash", "clash_end" -> {
				Vec3 side = new Vec3(-flat.z, 0, flat.x);
				Vec3 at = feet.add(flat.scale(11)).add(0, 1.6, 0);
				yield FxFactory.play(name, name.equals("clash") ? at.subtract(side.scale(6)) : at, name.equals("clash") ? at.add(side.scale(6)) : side, 0xFFB285FFL << 32 | 0xFFFF6A4DL);
			}
			default -> false;
		};
		return played ? 1 : 0;
	}
}
