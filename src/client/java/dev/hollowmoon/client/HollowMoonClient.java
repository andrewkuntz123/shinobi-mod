package dev.hollowmoon.client;

import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import net.fabricmc.api.ClientModInitializer;

public final class HollowMoonClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FxEngine.init();
		FxPreviewCommand.init();
	}
}
