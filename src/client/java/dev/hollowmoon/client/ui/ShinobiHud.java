package dev.hollowmoon.client.ui;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.tutorial.Lesson;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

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
		int need = Math.round(full * Math.min(1, data.costOf(jutsu) / data.maxChakra()));
		g.fill(x + 8 + need, y + 15, x + 9 + need, y + 22, data.chakra() >= data.costOf(jutsu) ? MOON : 0xFFFF4F6B);

		if (Watched.ownEyes() > 0) {
			ScreenFx.moon(g, x + WIDTH + 9, y + 9, 6, Watched.ownEyes(), 0xFFDFF6FF);
		}

		Watched.OwlState owl = Watched.ownOwl();
		boolean vessel = data.masteryOf(Vessel.KEY) > 0;
		if (vessel) {
			// Under the panel: how far the seal has cracked, or how much grip is left.
			boolean loose = owl.stage() == Vessel.LOOSED;
			float part = (loose ? owl.grip() : owl.leak()) / 100;
			int top = y + 52;
			g.fill(x, top, x + WIDTH, top + 14, INK);
			int tint = owl.wild() ? 0xFFFF3B4E : loose ? part < 0.3F ? 0xFFFF7A4E : 0xFFFFC94A : 0xFFB9C8FF;
			g.fill(x, top, x + 2, top + 14, tint);
			String name = owl.wild() ? "She flies alone" : loose ? "Grip" : part >= 1 ? "Unseal: " + ShinobiInput.UNSEAL.getTranslatedKeyMessage().getString() : "Seal";
			g.text(font, name, x + 8, top + 3, tint);
			int from = x + 14 + font.width(name);
			int room = x + WIDTH - 6 - from;
			if (room > 10) {
				g.fill(from, top + 5, from + room, top + 9, 0xFF1A1C38);
				g.fill(from, top + 5, from + Math.round(room * Math.min(1, part)), top + 9, tint);
			}
		}

		boolean unlocked = data.knows(jutsu) || owl.stage() == Vessel.LOOSED;
		g.text(font, unlocked ? jutsu.title() : jutsu.title() + " (" + jutsu.rank().title + ")", x + 8, y + 26, unlocked ? jutsu.element().color : DIM);

		List<Jutsu> kit = ShinobiInput.kit();
		int pitch = Math.min(16, (WIDTH - 12) / kit.size());
		int wide = pitch - 3;
		int slot = x + 8;
		for (Jutsu each : kit) {
			boolean active = each == jutsu;
			boolean known = data.knows(each) || owl.stage() == Vessel.LOOSED;
			g.fill(slot, y + 39, slot + wide, y + 44, known ? each.element().color : 0xFF2A2C44);
			int wait = Math.round(wide * ShinobiInput.cooldown(each.id()));
			g.fill(slot, y + 39, slot + wait, y + 44, 0xD0080A18);
			if (active) {
				g.outline(slot - 1, y + 38, wide + 2, 7, 0xFFFFFFFF);
			}
			slot += pitch;
		}
		lesson(g, font, data, x, y + (vessel ? 70 : 54));
	}

	/** What to try next, with the player's own keys in it. */
	private static void lesson(GuiGraphicsExtractor g, Font font, ShinobiData data, int x, int y) {
		Lesson lesson = Lesson.next(data);
		if (lesson == null || !VisualConfig.get().showLessons) {
			return;
		}
		List<FormattedCharSequence> lines = font.split(Component.literal(Guide.brief(lesson)), WIDTH - 14);
		int high = 19 + lines.size() * 9;
		g.fill(x, y, x + WIDTH, y + high, INK);
		g.fill(x, y, x + 2, y + high, 0xFFFFD27A);
		g.text(font, lesson.title, x + 8, y + 5, 0xFFFFD27A);
		int row = y + 16;
		for (FormattedCharSequence line : lines) {
			g.text(font, line, x + 8, row, MOON);
			row += 9;
		}
	}
}
