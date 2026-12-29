package dev.hollowmoon.client.ui;

import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.mission.Mission;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Finger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The Shinobi Scroll: rank, techniques, missions, the village and the guide on one unrolled sheet. */
public final class ScrollScreen extends Screen {
	public enum Tab {
		PATH("Path"), TECHNIQUES("Jutsu"), MISSIONS("Missions"), VILLAGE("Village"), BONDS("Bonds"), GUIDE("Guide"), SETTINGS("Settings");

		private final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean has(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	public static final int W = 316;
	public static final int H = 214;
	private static final int MOON = 0xFFDCE4FF;
	private static final int DIM = 0xFF7C84A8;
	private static final int GOLD = 0xFFFFD27A;
	private static final String[] GIFTS = {"", "Mistsense: reveal every heartbeat nearby", "Ironblood: skin hardens into plate",
		"Starthread: pull yourself to what you see", "Nightbloom: vanish, stronger in the dark",
		"Phase Eyes: a moon wakes in each eye"};
	private static final int[] CLAN_COLORS = {DIM, 0xFF3DD6C8, 0xFFE0A64B, 0xFFB285FF, 0xFF8FA2FF, 0xFFDFF6FF};
	private final List<Hit> hits = new ArrayList<>();
	private Tab tab;
	private String group;
	private Lesson reading;

	/** Opens the guide at one lesson. */
	public void read(Lesson lesson) {
		group = lesson.group;
		reading = lesson;
	}

	public ScrollScreen(Tab tab) {
		super(Component.literal("Shinobi Scroll"));
		this.tab = tab;
		Player player = Minecraft.getInstance().player;
		Lesson next = player == null ? null : Lesson.next(ShinobiData.of(player));
		reading = next == null ? Lesson.CLAN : next;
		group = reading.group;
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
		int used = 0;
		for (Tab each : Tab.values()) {
			used += font.width(each.label);
		}
		int gap = (W - 24 - used) / (Tab.values().length - 1);
		int tx = x + 12;
		for (Tab each : Tab.values()) {
			String name = each.label;
			g.text(font, name, tx, y + 10, each == tab ? GOLD : DIM);
			if (each == tab) {
				g.fill(tx, y + 20, tx + font.width(name), y + 21, GOLD);
			}
			hits.add(new Hit(tx - 3, y + 6, font.width(name) + 6, 16, () -> tab = each));
			tx += font.width(name) + gap;
		}
		g.fill(x + 12, y + 25, x + W - 12, y + 26, 0x40DCE4FF);
		switch (tab) {
			case PATH -> path(g, data, x + 12, y + 34);
			case TECHNIQUES -> techniques(g, data, x + 12, y + 34);
			case MISSIONS -> missions(g, data, x + 12, y + 34);
			case VILLAGE -> village(g, x + 12, y + 34);
			case GUIDE -> guide(g, data, x + 12, y + 34);
			case BONDS -> bonds(g, data, x + 12, y + 34);
			case SETTINGS -> settings(g, x + 12, y + 34);
		}
	}

	/** Rank first and largest, then how far the next one is, then the clan. */
	private void path(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		int full = W - 24;
		Rank rank = data.rank();
		Rank next = rank == Rank.ECLIPSE ? null : Rank.values()[rank.ordinal() + 1];
		g.pose().pushMatrix();
		g.pose().translate(x, y - 2);
		g.pose().scale(2, 2);
		g.text(font, "Rank: ", 0, 0, MOON);
		g.text(font, rank.title, font.width("Rank: "), 0, GOLD);
		g.pose().popMatrix();
		String renown = data.xp() + " renown";
		g.text(font, renown, x + full - font.width(renown), y - 2, MOON);
		String left = next == null ? "Highest rank" : next.xpNeeded - data.xp() + " to " + next.title;
		g.text(font, left, x + full - font.width(left), y + 8, DIM);
		float part = next == null ? 1 : (data.xp() - rank.xpNeeded) / (float) (next.xpNeeded - rank.xpNeeded);
		g.fill(x, y + 20, x + full, y + 25, 0xFF1A1C38);
		g.fillGradient(x, y + 20, x + Math.round(full * Math.clamp(part, 0.0F, 1.0F)), y + 25, 0xFFFFE9B8, GOLD);
		int step = (full - 9) / 4;
		g.fill(x + 4, y + 36, x + 4 + step * 4, y + 37, 0xFF2A2C54);
		for (Rank each : Rank.values()) {
			int cx = x + step * each.ordinal();
			boolean reached = rank.atLeast(each);
			g.fill(cx, y + 32, cx + 9, y + 41, reached ? GOLD : 0xFF2A2C54);
			g.fill(cx + 2, y + 34, cx + 7, y + 39, each == rank ? 0xFFFFFFFF : 0xFF0B0D20);
			int at = Math.clamp(cx + 4 - font.width(each.title) / 2, x, x + full - font.width(each.title));
			g.text(font, each.title, at, y + 44, reached ? MOON : DIM);
		}
		y += 14;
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
			boolean known = data.knows(jutsu);
			int c = known ? jutsu.element().color : DIM;
			button(g, cx, cy, wide, 20, c, known ? () -> ShinobiInput.select(jutsu) : null);
			g.text(font, jutsu.title(), cx + 7, cy + 2, c);
			g.text(font, known ? Math.round(data.costOf(jutsu)) + " chakra, " + jutsu.cooldown() / 20 + "s" : jutsu.earned() ? "Defeat Hollowmaw" : "At " + jutsu.rank().title, cx + 7, cy + 11, DIM);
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

	/** The rebuilding of Tsukikage: what the builders need now, and what has been put back. */
	private void village(GuiGraphicsExtractor g, int x, int y) {
		int stage = Watched.stage();
		int full = W - 24;
		Chapter now = Chapter.at(stage);
		if (now == null) {
			boolean stands = stage == Chapter.COMPLETE;
			g.text(font, stands ? "Tsukikage stands" : stage == Chapter.BEFORE ? "Tsukikage sleeps under its moon" : "There is no village in this world", x, y + 4, stands ? GOLD : MOON);
			g.text(font, stands ? "Every wall is up and the shard is lit." : stage == Chapter.BEFORE ? "For now." : "An operator can raise one with /tsukikage build.", x, y + 18, DIM);
			if (!stands) {
				return;
			}
		} else {
			g.fill(x, y - 3, x + full, y + 76, 0x50000010);
			g.fill(x, y - 3, x + 2, y + 76, GOLD);
			g.text(font, now.title, x + 8, y + 2, GOLD);
			String reward = "+" + now.renown + " renown";
			g.text(font, reward, x + full - 6 - font.width(reward), y + 2, DIM);
			g.text(font, now.brief, x + 8, y + 14, MOON);
			boolean brings = false;
			boolean defends = false;
			for (int i = 0; i < now.tasks.size(); i++) {
				Chapter.Task task = now.tasks.get(i);
				int done = Math.min(task.amount(), Watched.progress(i));
				int row = y + 27 + i * 14;
				boolean ready = done >= task.amount();
				g.text(font, task.text(), x + 8, row, ready ? 0xFF7CFFD0 : MOON);
				String count = ready ? "Done" : done + " / " + task.amount();
				g.text(font, count, x + full - 6 - font.width(count), row, ready ? 0xFF7CFFD0 : GOLD);
				g.fill(x + 8, row + 10, x + full - 6, row + 11, 0xFF2A2C54);
				g.fill(x + 8, row + 10, x + 8 + (full - 14) * done / task.amount(), row + 11, ready ? 0xFF7CFFD0 : GOLD);
				brings |= !ready && task.kind() == Chapter.Kind.BRING;
				defends |= !ready && task.kind() == Chapter.Kind.DEFEND;
			}
			g.text(font, now.restores, x + full - 6 - font.width(now.restores), y + 61, DIM);
			int bx = x + 8;
			if (brings) {
				bx = act(g, bx, y + 57, "Hand over materials", () -> send("deliver", ""));
			}
			if (defends) {
				act(g, bx, y + 57, "Light the ward lamp", () -> {
					send("ward", "");
					onClose();
				});
			}
		}
		int top = now == null ? y + 38 : y + 83;
		for (Chapter chapter : Chapter.values()) {
			int rows = Chapter.COMPLETE / 2;
			int row = top + chapter.ordinal() % rows * (now == null ? 15 : 13);
			int column = x + chapter.ordinal() / rows * (full / 2 + 4);
			boolean built = chapter.ordinal() < stage;
			int c = built ? 0xFF7CFFD0 : chapter == now ? GOLD : DIM;
			g.fill(column, row + 1, column + 6, row + 7, built || chapter == now ? c : 0xFF2A2C54);
			g.text(font, chapter.title, column + 12, row, c);
		}
		if (now == null) {
			boolean may = ShinobiData.of(minecraft.player).rank().atLeast(Rank.SHADE);
			g.fill(x, y + 134, x + full, y + 176, 0x50000010);
			g.fill(x, y + 134, x + 2, y + 176, 0xFFB08CFF);
			g.text(font, may ? "Something moves behind the light." : "The shard stays cold under your hand.", x + 8, y + 139, MOON);
			if (may) {
				act(g, x + 8, y + 155, "Enter the shard", () -> {
					send("shard", "");
					onClose();
				});
			} else {
				g.text(font, "It opens to a Shade.", x + 8, y + 155, DIM);
			}
		}
	}

	private int act(GuiGraphicsExtractor g, int x, int y, String name, Runnable action) {
		int w = font.width(name) + 14;
		button(g, x, y, w, 15, 0xFF7CFFD0, action);
		g.text(font, name, x + 8, y + 4, 0xFF7CFFD0);
		return x + w + 6;
	}

	/** Every lesson, in groups. The current one is marked, and any of them can be read. */
	private void guide(GuiGraphicsExtractor g, ShinobiData data, int x, int y) {
		int full = W - 24;
		int gx = x;
		int learned = 0;
		for (Lesson lesson : Lesson.values()) {
			learned += lesson.learned(data) ? 1 : 0;
		}
		for (String each : Arrays.stream(Lesson.values()).map(lesson -> lesson.group).distinct().toList()) {
			boolean open = each.equals(group);
			g.text(font, each, gx, y, open ? GOLD : DIM);
			hits.add(new Hit(gx - 3, y - 4, font.width(each) + 6, 15, () -> {
				group = each;
				reading = Arrays.stream(Lesson.values()).filter(lesson -> lesson.group.equals(each)).findFirst().orElse(reading);
			}));
			gx += font.width(each) + 11;
		}
		Lesson next = Lesson.next(data);
		int row = y + 14;
		for (Lesson lesson : Lesson.values()) {
			if (!lesson.group.equals(group)) {
				continue;
			}
			boolean done = lesson.learned(data);
			boolean open = data.rank().atLeast(lesson.rank);
			int c = done ? 0xFF7CFFD0 : lesson == next ? GOLD : open ? MOON : DIM;
			if (lesson == reading) {
				g.fill(x, row - 2, x + full, row + 9, 0x30DCE4FF);
			}
			g.fill(x + 4, row + 1, x + 10, row + 7, done ? c : 0xFF2A2C54);
			g.text(font, lesson.title, x + 16, row, c);
			String right = done ? "Learned" : !open ? "At " + lesson.rank.title : lesson == next ? "Next" : "";
			g.text(font, right, x + full - 4 - font.width(right), row, c);
			hits.add(new Hit(x, row - 2, full, 11, () -> reading = lesson));
			row += 11;
		}
		int box = y + 114;
		g.fill(x, box, x + full, y + 172, 0x50000010);
		g.fill(x, box, x + 2, y + 172, GOLD);
		g.text(font, reading.title, x + 8, box + 5, GOLD);
		String count = learned + " / " + Lesson.values().length + " learned";
		g.text(font, count, x + full - 6 - font.width(count), box + 5, DIM);
		int line = box + 17;
		for (FormattedCharSequence part : font.split(Component.literal(Guide.text(reading)), full - 16)) {
			g.text(font, part, x + 8, line, MOON);
			line += 10;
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
		setting(g, x, y + 50, "Effect distance", config.effectDistance + " blocks", way -> config.effectDistance += way * 32);
		setting(g, x, y + 72, "Effects at once", String.valueOf(config.maxEffects), way -> config.maxEffects += way * 16);
		setting(g, x, y + 94, "Chakra panel", config.showHud ? "Shown" : "Hidden", way -> config.showHud = !config.showHud);
		setting(g, x, y + 116, "Flashes and streaks", config.screenEffects ? "On" : "Off", way -> config.screenEffects = !config.screenEffects);
		setting(g, x, y + 138, "Lesson panel", config.showLessons ? "Shown" : "Hidden", way -> config.showLessons = !config.showLessons);
		g.text(font, "Technique volume follows Minecraft's Players slider.", x + 8, y + 163, DIM);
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
