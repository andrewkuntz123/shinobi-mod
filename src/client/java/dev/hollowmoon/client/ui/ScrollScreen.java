package dev.hollowmoon.client.ui;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.mission.Mission;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.world.Finger;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The Shinobi Scroll: path, techniques and missions on one unrolled sheet. */
public final class ScrollScreen extends Screen {
	public enum Tab { PATH, TECHNIQUES, MISSIONS, BONDS, SETTINGS }

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean has(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private static final int W = 316;
	private static final int H = 196;
	private static final int MOON = 0xFFDCE4FF;
	private static final int DIM = 0xFF7C84A8;
	private static final int GOLD = 0xFFFFD27A;
	private static final String[] GIFTS = {"", "Mistsense: reveal every heartbeat nearby", "Ironblood: skin hardens into plate",
		"Starthread: pull yourself to what you see", "Nightbloom: vanish, stronger in the dark",
		"Phase Eyes: a moon wakes in each eye, and waxes"};
	private static final int[] CLAN_COLORS = {DIM, 0xFF3DD6C8, 0xFFE0A64B, 0xFFB285FF, 0xFF8FA2FF, 0xFFDFF6FF};
	private final List<Hit> hits = new ArrayList<>();
	private Tab tab;

	public ScrollScreen(Tab tab) {
		super(Component.literal("Shinobi Scroll"));
		this.tab = tab;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (Hit hit : List.copyOf(hits)) {
			if (event.isLeftMouse() && hit.has(event.x(), event.y())) {
				hit.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		if (minecraft.player == null) {
			return;
		}
		hits.clear();
		int x = (width - W) / 2;
		int y = (height - H) / 2;
		g.fillGradient(x, y, x + W, y + H, 0xF00B0D20, 0xF0181438);
		for (int side : new int[] {x - 5, x + W}) {
			g.fillGradient(side, y - 5, side + 5, y + H + 5, 0xFF6A5230, 0xFF3A2A18);
			g.fill(side, y - 5, side + 5, y - 3, GOLD);
			g.fill(side, y + H + 3, side + 5, y + H + 5, GOLD);
		}
		ShinobiData data = ShinobiData.of(minecraft.player);
		g.text(font, "Scroll", x + 12, y + 10, MOON);
		int tx = x + W - 12;
		for (int i = Tab.values().length - 1; i >= 0; i--) {
			Tab each = Tab.values()[i];
			String name = each.name().charAt(0) + each.name().substring(1).toLowerCase(java.util.Locale.ROOT);
			tx -= font.width(name);
			g.text(font, name, tx, y + 10, each == tab ? GOLD : DIM);
			if (each == tab) {
				g.fill(tx, y + 20, tx + font.width(name), y + 21, GOLD);
			}
			hits.add(new Hit(tx - 3, y + 6, font.width(name) + 6, 16, () -> tab = each));
			tx -= 10;
		}
		g.fill(x + 12, y + 25, x + W - 12, y + 26, 0x40DCE4FF);
		switch (tab) {
			case PATH -> path(g, data, x + 12, y + 34);
			case TECHNIQUES -> techniques(g, data, x + 12, y + 34);
			case MISSIONS -> missions(g, data, x + 12, y + 34);
			case BONDS -> bonds(g, data, x + 12, y + 34);
			case SETTINGS -> settings(g, x + 12, y + 34);
		}
	}

	private void path(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		int step = (W - 24 - 10) / 4;
		g.fill(x + 5, y + 5, x + 5 + step * 4, y + 6, 0xFF2A2C54);
		for (Rank rank : Rank.values()) {
			int cx = x + step * rank.ordinal();
			boolean reached = data.rank().atLeast(rank);
			g.fill(cx, y, cx + 11, y + 11, reached ? GOLD : 0xFF2A2C54);
			g.fill(cx + 2, y + 2, cx + 9, y + 9, rank == data.rank() ? 0xFFFFFFFF : 0xFF0B0D20);
			int tx = Math.clamp(cx + 5 - font.width(rank.title) / 2, x, x + W - 24 - font.width(rank.title));
			g.text(font, rank.title, tx, y + 15, reached ? MOON : DIM);
		}
		Rank next = data.rank() == Rank.ECLIPSE ? null : Rank.values()[data.rank().ordinal() + 1];
		g.text(font, "Renown " + data.xp() + (next == null ? "" : " / " + next.xpNeeded), x, y + 32, MOON);
		if (data.clan() != Clan.NONE) {
			int c = CLAN_COLORS[data.clan().ordinal()];
			g.text(font, "Clan " + data.clan().title, x, y + 52, c);
			g.text(font, GIFTS[data.clan().ordinal()], x, y + 65, MOON);
			g.text(font, "Press " + ShinobiInput.BLOODLINE.getTranslatedKeyMessage().getString() + " to awaken it.", x, y + 78, DIM);
			if (data.clan() == Clan.KAGAMORI) {
				int growth = data.masteryOf(PhaseEyes.KEY);
				PhaseEyes.Phase phase = PhaseEyes.phaseFor(growth);
				for (PhaseEyes.Phase each : PhaseEyes.Phase.values()) {
					int row = y + 92 + each.ordinal() * 13;
					boolean reached = each.ordinal() <= phase.ordinal();
					ScreenFx.moon(g, x + 5, row + 4, 4, each.ordinal() + 1, reached ? 0xFFDFF6FF : 0xFF3A3E60);
					g.text(font, reached ? each.gift : each.title + " at " + growth + " / " + each.growth, x + 15, row, reached ? MOON : DIM);
				}
			}
			String beast = data.contract().isEmpty() ? "none" : ModEntities.beast(data.contract()).getDescription().getString();
			g.text(font, "Contract: " + beast, x, y + 148, data.contract().isEmpty() ? DIM : GOLD);
			return;
		}
		g.text(font, "Choose your bloodline. This is permanent.", x, y + 48, GOLD);
		for (Clan clan : Clan.values()) {
			if (clan != Clan.NONE) {
				int row = y + 61 + (clan.ordinal() - 1) * 19;
				button(g, x, row, W - 24, 17, CLAN_COLORS[clan.ordinal()], () -> send("clan", clan.name()));
				g.text(font, clan.title, x + 8, row + 5, CLAN_COLORS[clan.ordinal()]);
				g.text(font, GIFTS[clan.ordinal()], x + 66, row + 5, MOON);
			}
		}
	}

	private void techniques(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		int wide = (W - 24 - 6) / 2;
		int index = 0;
		for (Jutsu jutsu : JutsuRegistry.all()) {
			int cx = x + index % 2 * (wide + 6);
			int cy = y + index / 2 * 22;
			boolean known = data.rank().atLeast(jutsu.rank());
			int c = known ? jutsu.element().color : DIM;
			button(g, cx, cy, wide, 20, c, known ? () -> ShinobiInput.select(jutsu) : null);
			g.text(font, jutsu.title(), cx + 7, cy + 2, c);
			g.text(font, known ? Math.round(jutsu.cost()) + " chakra, " + jutsu.cooldown() / 20 + "s" : "At " + jutsu.rank().title, cx + 7, cy + 11, DIM);
			String mastery = String.valueOf(Math.min(100, data.masteryOf(jutsu.id())));
			g.text(font, mastery, cx + wide - 5 - font.width(mastery), cy + 11, known ? MOON : DIM);
			index++;
		}
	}

	/** Everyone tied to the player: the squad, the owl, and the five they are hunting. */
	private void bonds(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		boolean squad = data.masteryOf(Squad.KEY) > 0;
		button(g, x, y, W - 24, 19, 0xFF7CFFD0, squad ? () -> send("disband", "") : null);
		g.text(font, "Squad", x + 8, y + 5, 0xFF7CFFD0);
		g.text(font, squad ? "Suzu Arden and Jiro Fenn" : "Ask Captain Sorrel in Tsukikage", x + 62, y + 5, squad ? MOON : DIM);
		if (squad) {
			g.text(font, "(part)", x + W - 32 - font.width("(part)"), y + 5, DIM);
		}
		boolean vessel = data.masteryOf(Vessel.KEY) > 0;
		button(g, x, y + 22, W - 24, 19, 0xFFFFC94A, null);
		g.text(font, "Nagihane", x + 8, y + 27, 0xFFFFC94A);
		g.text(font, vessel ? "Wounds crack the seal, " + ShinobiInput.UNSEAL.getTranslatedKeyMessage().getString() + " frees her" : "Needs a Sealing Tag", x + 62, y + 27, vessel ? MOON : DIM);
		g.text(font, "The Five Fingers of the Ashen Hand", x, y + 49, 0xFFFF6A5A);
		for (Finger finger : Finger.values()) {
			int row = y + 61 + finger.ordinal() * 19;
			boolean caught = finger.caught(data);
			boolean open = finger.open(data);
			int c = open ? finger.style.color : DIM;
			button(g, x, row, W - 24, 17, c, open ? () -> {
				send("hunt", finger.name());
				onClose();
			} : null);
			g.text(font, caught || open ? finger.title : "?", x + 8, row + 5, c);
			g.text(font, caught || open ? finger.style.title : "", x + 104, row + 5, DIM);
			String right = caught ? "Finished" : open ? "Track" : data.rank().atLeast(finger.rank) ? "No trail yet" : "At " + finger.rank.title;
			g.text(font, right, x + W - 32 - font.width(right), row + 5, open ? GOLD : DIM);
		}
	}

	private void missions(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		MissionLog log = MissionLog.of(minecraft.player);
		for (Mission mission : Mission.ALL) {
			boolean active = mission.id().equals(log.active());
			boolean open = log.active().isEmpty() && data.rank().atLeast(mission.grade().rank);
			int c = active || open ? mission.grade().color : DIM;
			button(g, x, y, W - 24, 19, c, active ? () -> send("abandon", "") : open ? () -> send("mission", mission.id()) : null);
			if (active) {
				g.fill(x + 2, y + 17, x + 2 + (W - 26) * log.progress() / mission.amount(), y + 19, c);
			}
			g.text(font, mission.title(), x + 8, y + 5, c);
			String right = active ? log.progress() + " / " + mission.amount() + "  (abandon)" : mission.grade().title + "  +" + mission.grade().xp;
			g.text(font, right, x + W - 32 - font.width(right), y + 5, active ? GOLD : DIM);
			y += 22;
		}
	}

	private void settings(GuiGraphicsExtractor g, int x, int y) {
		VisualConfig config = VisualConfig.get();
		g.text(font, "Presets", x + 8, y + 6, DIM);
		String[] presets = {"Performance", "Balanced", "Cinematic"};
		for (int i = 0; i < 3; i++) {
			int bx = x + 66 + i * 76;
			int level = i;
			button(g, bx, y, 72, 19, GOLD, () -> {
				config.effectDistance = new int[] {64, 160, 256}[level];
				config.maxEffects = new int[] {24, 96, 256}[level];
				config.screenShake = new double[] {0.5, 1, 1.25}[level];
				config.save();
			});
			g.text(font, presets[i], bx + 36 - font.width(presets[i]) / 2, y + 6, MOON);
		}
		setting(g, x, y + 28, "Screen shake", Math.round(config.screenShake * 100) + "%", way -> config.screenShake += way * 0.25);
		setting(g, x, y + 52, "Effect distance", config.effectDistance + " blocks", way -> config.effectDistance += way * 32);
		setting(g, x, y + 76, "Effects at once", String.valueOf(config.maxEffects), way -> config.maxEffects += way * 16);
		setting(g, x, y + 100, "Chakra panel", config.showHud ? "Shown" : "Hidden", way -> config.showHud = !config.showHud);
		setting(g, x, y + 124, "Flashes and speed lines", config.screenEffects ? "On" : "Off", way -> config.screenEffects = !config.screenEffects);
		g.text(font, "Technique volume follows Minecraft's Players slider.", x + 8, y + 150, DIM);
	}

	private void setting(GuiGraphicsExtractor g, int x, int y, String name, String value, java.util.function.IntConsumer change) {
		button(g, x, y, W - 24, 20, 0xFF8FA2FF, null);
		g.text(font, name, x + 8, y + 6, MOON);
		g.text(font, value, x + 190 - font.width(value) / 2, y + 6, GOLD);
		for (int way = -1; way <= 1; way += 2) {
			int bx = way < 0 ? x + 130 : x + 232;
			int step = way;
			button(g, bx, y + 2, 18, 16, GOLD, () -> {
				change.accept(step);
				VisualConfig.get().save();
			});
			g.text(font, way < 0 ? "-" : "+", bx + 7, y + 6, MOON);
		}
	}

	private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int accent, Runnable action) {
		g.fill(x, y, x + w, y + h, 0x50000010);
		g.fill(x, y, x + 2, y + h, accent);
		if (action != null) {
			hits.add(new Hit(x, y, w, h, action));
		}
	}

	private static void send(String kind, String id) {
		if (ClientPlayNetworking.canSend(Payloads.Choose.TYPE)) {
			ClientPlayNetworking.send(new Payloads.Choose(kind, id));
		}
	}
}
