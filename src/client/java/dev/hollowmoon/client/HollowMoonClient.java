package dev.hollowmoon.client;

import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.fx.FxFactory;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.client.input.Footwork;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.render.ModRenderers;
import dev.hollowmoon.client.ui.DialogueScreen;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.client.ui.ScreenFx;
import dev.hollowmoon.client.ui.ShinobiHud;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.network.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class HollowMoonClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		VisualConfig.load();
		FxEngine.init();
		FxPreviewCommand.init();
		ShinobiInput.init();
		Footwork.init();
		ScreenFx.init();
		ShinobiHud.init();
		Watched.init();
		ModRenderers.init();
		Theater.init();
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Talk.TYPE,
			(payload, context) -> context.client().gui.setScreen(new DialogueScreen(Role.byName(payload.role()), payload.line())));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Effect.TYPE,
			(payload, context) -> FxFactory.play(payload.effect(), payload.origin(), payload.aim(), payload.seed()));
	}
}
