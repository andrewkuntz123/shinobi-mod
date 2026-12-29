package dev.hollowmoon.client.ui;

import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.story.Script;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Black bars, captions and fades over the attack. Two presses of any of the skip keys leave it. */
public final class CutsceneScreen extends Screen {
	private record Caption(int from, int to, String text) {
	}

	private static final Caption[] CAPTIONS = {
		new Caption(14, 62, "Tsukikage kept a piece of the moon over its lake, and slept well under it."),
		new Caption(70, 118, "Then something inside the moon woke up, and knocked."),
		new Caption(150, 192, "The Warden rang the bell once. There was no time for twice."),
		new Caption(322, 352, "It was not looking for anyone. That was the worst of it."),
		new Caption(440, 472, "It only wanted the light."),
		new Caption(540, 604, "So Ishe gave it the light. All of it, at once, with a door that shuts."),
		new Caption(650, 734, "By morning the shard was dark, and there was nothing left to break."),
		new Caption(742, 818, "Five people were still standing. Then you walked in through the gate."),
	};
	private static final int PATIENCE = 60;
	private int age;
	private int askedAt = -1000;

	public CutsceneScreen() {
		super(Component.literal("The night of the attack"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
	}

	@Override
	public void tick() {
		age++;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		skip();
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return true;
	}

	private void skip() {
		if (age - askedAt < PATIENCE && age > askedAt + 1) {
			Theater.send("skip");
		}
		askedAt = age;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		if (!Theater.playing()) {
			g.fill(0, 0, width, height, 0xFF000000);
			int glow = 90 + (int) (60 * Math.sin((age + partial) * 0.12));
			g.centeredText(font, "Years before you came here", width / 2, height / 2 - 4, glow << 24 | 0xDCE4FF);
			ask(g, partial);
			return;
		}
		double now = Theater.time(partial);
		int bar = Math.round(height * 0.11F);
		g.fill(0, 0, width, bar, 0xFF000000);
		g.fill(0, height - bar, width, height, 0xFF000000);
		for (Caption caption : CAPTIONS) {
			if (now >= caption.from && now < caption.to) {
				double alpha = Math.min(1, Math.min((now - caption.from) / 8, (caption.to - now) / 8));
				int a = Math.max(8, (int) (alpha * 255));
				int y = height - bar - 16;
				int half = font.width(caption.text) / 2 + 8;
				g.fill(width / 2 - half, y - 5, width / 2 + half, y + 13, a * 5 / 8 << 24 | 0x05060F);
				g.centeredText(font, caption.text, width / 2, y, a << 24 | 0xE8EEFF);
			}
		}
		title(g, now - Script.ROARS - 10, height - bar);
		ask(g, partial);
		veil(g, 0x000000, 1 - now / 24);
		boolean lively = VisualConfig.get().screenEffects;
		int flash = lively ? 0xFFFFFF : 0x000000;
		veil(g, flash, now < Script.SEALED - 3 ? 0 : now < Script.SEALED ? (now - Script.SEALED + 3) / 3 : lively ? 1 - (now - Script.SEALED - 6) / 18 : 0);
		// Night turns to morning behind black.
		veil(g, 0x000000, now < Script.DAWN - 14 ? 0 : now < Script.DAWN + 2 ? (now - Script.DAWN + 14) / 8 : 1 - (now - Script.DAWN - 4) / 16);
		veil(g, 0x000000, (now - Script.END + 14) / 12);
	}

	/** Its name, low and to the left, so that nothing stands between it and the viewer. */
	private void title(GuiGraphicsExtractor g, double t, int floor) {
		if (t < 0 || t > 74) {
			return;
		}
		int a = Math.max(8, (int) (255 * Math.min(1, Math.min(t / 5, (74 - t) / 12))));
		g.pose().pushMatrix();
		g.pose().translate(18 - (float) (30 * Math.pow(Math.max(0, 1 - t / 8), 2)), floor - 50);
		g.pose().scale(3, 3);
		g.text(font, "Hollowmaw", 0, 0, a << 24 | 0xF2F4FF);
		g.pose().popMatrix();
		int line = (int) (font.width("Hollowmaw") * 3 * Math.min(1, t / 14));
		g.fill(18, floor - 23, 18 + line, floor - 22, a << 24 | 0xB9A8FF);
		if (t > 12) {
			g.text(font, "What the moon was hollow for", 19, floor - 17, a << 24 | 0xB9A8FF);
		}
	}

	private void ask(GuiGraphicsExtractor g, float partial) {
		if (age - askedAt < PATIENCE) {
			String text = "Press any key again to skip";
			g.text(font, text, width - 10 - font.width(text), 8, 0xFFFFD27A);
		}
	}

	private void veil(GuiGraphicsExtractor g, int rgb, double alpha) {
		int a = (int) (Math.clamp(alpha, 0.0, 1.0) * 255);
		if (a > 0) {
			g.fill(0, 0, width, height, a << 24 | rgb);
		}
	}
}
