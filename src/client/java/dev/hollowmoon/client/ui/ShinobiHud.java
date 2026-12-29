package dev.hollowmoon.client.ui;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Compact top-left panel, clear of chat and hotbar: rank, chakra, and the row of techniques. */
public final class ShinobiHud {
	private static final int WIDTH = 132;
	private static final int INK = 0xB8080A18;
	private static final int MOON = 0xFFDCE4FF;
	private static final int DIM = 0xFF7C84A8;
	private static float shownChakra = 100;

	private ShinobiHud() {
	}

	public static void init() {
		HudElementRegistry.addLast(HollowMoon.id("shinobi"), ShinobiHud::draw);
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.player.isSpectator() || !VisualConfig.get().showHud || ScreenFx.introducing()) {
			return;
		}
		ShinobiData data = ShinobiData.of(client.player);
		Jutsu jutsu = ShinobiInput.selected();
		Font font = client.font;
		int x = 8;
		int y = 26;
		g.fillGradient(x, y, x + WIDTH, y + 50, INK, 0xD0141030);
		g.fill(x, y, x + 2, y + 50, jutsu.element().color);

		g.text(font, data.rank().title, x + 8, y + 5, MOON);
		String amount = Math.round(data.chakra()) + " / " + Math.round(data.maxChakra());
		g.text(font, amount, x + WIDTH - 6 - font.width(amount), y + 5, DIM);

		shownChakra += (data.chakra() - shownChakra) * 0.18F;
		int full = WIDTH - 14;
		int trail = Math.round(full * Math.min(1, shownChakra / data.maxChakra()));
		int now = Math.round(full * Math.min(1, data.chakra() / data.maxChakra()));
		g.fill(x + 8, y + 16, x + 8 + full, y + 21, 0xFF1A1C38);
		g.fill(x + 8, y + 16, x + 8 + trail, y + 21, 0xFFFFFFFF);
		g.fillGradient(x + 8, y + 16, x + 8 + now, y + 21, 0xFF8FA2FF, 0xFF5A4BFF);
		int need = Math.round(full * Math.min(1, jutsu.cost() / data.maxChakra()));
		g.fill(x + 8 + need, y + 15, x + 9 + need, y + 22, data.chakra() >= jutsu.cost() ? MOON : 0xFFFF4F6B);

		if (Watched.ownEyes() > 0) {
			ScreenFx.moon(g, x + WIDTH + 9, y + 9, 6, Watched.ownEyes(), 0xFFDFF6FF);
		}

		boolean unlocked = data.rank().atLeast(jutsu.rank());
		g.text(font, unlocked ? jutsu.title() : jutsu.title() + " (" + jutsu.rank().title + ")", x + 8, y + 26, unlocked ? jutsu.element().color : DIM);

		int pitch = (WIDTH - 12) / JutsuRegistry.all().size();
		int wide = pitch - 3;
		int slot = x + 8;
		for (Jutsu each : JutsuRegistry.all()) {
			boolean active = each == jutsu;
			boolean known = data.rank().atLeast(each.rank());
			g.fill(slot, y + 39, slot + wide, y + 44, known ? each.element().color : 0xFF2A2C44);
			int wait = Math.round(wide * ShinobiInput.cooldown(each.id()));
			g.fill(slot, y + 39, slot + wait, y + 44, 0xD0080A18);
			if (active) {
				g.outline(slot - 1, y + 38, wide + 2, 7, 0xFFFFFFFF);
			}
			slot += pitch;
		}
	}
}
