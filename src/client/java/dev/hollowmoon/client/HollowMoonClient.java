package dev.hollowmoon.client;

import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.fx.FxFactory;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.ui.ShinobiHud;
import dev.hollowmoon.network.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class HollowMoonClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FxEngine.init();
		FxPreviewCommand.init();
		ShinobiInput.init();
		ShinobiHud.init();
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Effect.TYPE,
			(payload, context) -> FxFactory.play(payload.effect(), payload.origin(), payload.aim(), payload.seed()));
	}
}
