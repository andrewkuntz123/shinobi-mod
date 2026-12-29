package dev.hollowmoon.client.ui;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.fx.FxMath;
import dev.hollowmoon.client.fx.Glyphs;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.jutsu.Sign;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Everything drawn across the whole view: speed lines, impact frames, signs, the clash bar, boss titles and the open-eye tint. */
public final class ScreenFx {
	private static final int IMPACT_REST = 30;
	private static final int INTRO = 80;
	private static int clock;
	private static int impactAt = -1000;
	private static int blinkAt = -1000;
	private static int introAt = -1000;
	private static int rushUntil = -1000;
	private static String title = "";
	private static String line = "";
	private static int tint;

	private ScreenFx() {
	}

	public static void init() {
		HudElementRegistry.addLast(HollowMoon.id("screen"), ScreenFx::draw);
		HudElementRegistry.replaceElement(VanillaHudElements.CHAT, chat -> g -> {
			if (!Theater.playing()) {
				chat.extractRenderState(g);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!client.isPaused()) {
				clock++;
			}
		});
	}

	/** One hard black-and-white beat on a heavy hit. Never more than once in a second and a half. */
	public static void impact() {
		if (VisualConfig.get().screenEffects && clock - impactAt >= IMPACT_REST) {
			impactAt = clock;
		}
	}

	public static void rush(int ticks) {
		rushUntil = clock + ticks;
	}

	public static void blink() {
		blinkAt = clock;
	}

	public static void introduce(String name, String epithet, int color) {
		title = name;
		line = epithet;
		tint = color;
		introAt = clock;
	}

	public static boolean introducing() {
		return clock - introAt < INTRO;
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float now = clock + partial;
		int w = g.guiWidth();
		int h = g.guiHeight();
		boolean lively = VisualConfig.get().screenEffects;
		if (lively && Watched.ownEyes() > 0) {
			gaze(g, w, h, now);
		}
		if (now - blinkAt < 9) {
			lids(g, w, h, (now - blinkAt) / 9);
		}
		if (lively && now < rushUntil) {
			spikes(g, w, h, clock, 46, 0.5F, 0xFFFFFF, Math.min(1, (rushUntil - now) / 5) * 0.55F);
		}
		Watched.Weave weave = Watched.weaveOf(client.player.getId());
		if (weave != null && client.options.getCameraType().isFirstPerson()) {
			signs(g, client.font, w, h, weave, partial);
		}
		if (Watched.clashing()) {
			clash(g, client.font, w, h, now);
		}
		if (now - introAt < INTRO) {
			intro(g, client.font, w, h, now - introAt);
		}
		int beat = clock - impactAt;
		if (beat >= 0 && beat < 3) {
			boolean pale = beat == 0;
			g.fill(0, 0, w, h, pale ? 0xC8FFFFFF : beat == 1 ? 0xC0050510 : 0x50050510);
			spikes(g, w, h, clock, 64, 0.3F, pale ? 0x050510 : 0xFFFFFF, beat == 2 ? 0.4F : 0.95F);
		}
	}

	/** Thin wedges from the edge of the view toward its middle. */
	private static void spikes(GuiGraphicsExtractor g, int w, int h, int seed, int count, float reach, int rgb, float alpha) {
		int far = (int) Math.hypot(w, h) / 2 + 4;
		for (int i = 0; i < count; i++) {
			double angle = (i + FxMath.rand(seed, i)) * Math.TAU / count;
			int inner = (int) (far * (reach + 0.4 * FxMath.rand(seed, i + 200)));
			int thick = 1 + (int) (FxMath.rand(seed, i + 400) * 3);
			g.pose().pushMatrix();
			g.pose().translate(w / 2F, h / 2F);
			g.pose().rotate((float) angle);
			for (int layer = 0; layer < 3; layer++) {
				int from = inner + (far - inner) * layer / 3;
				int half = thick * (layer + 1) / 2;
				g.fillGradient(-half, from, half + 1, far, (int) (alpha * 40) << 24 | rgb, (int) (alpha * 150) << 24 | rgb);
			}
			g.pose().popMatrix();
		}
	}

	private static void gaze(GuiGraphicsExtractor g, int w, int h, float now) {
		int pulse = 70 + (int) (14 * Math.sin(now * 0.12));
		int deep = pulse << 24 | 0x0B2A44;
		g.fillGradient(0, 0, w, h / 3, deep, 0x000B2A44);
		g.fillGradient(0, h - h / 3, w, h, 0x000B2A44, deep);
		int strips = 24;
		for (int i = 0; i < strips; i++) {
			int a = pulse * (strips - i) / strips;
			int x0 = w / 6 * i / strips;
			int x1 = w / 6 * (i + 1) / strips;
			g.fill(x0, 0, x1, h, a << 24 | 0x0B2A44);
			g.fill(w - x1, 0, w - x0, h, a << 24 | 0x0B2A44);
		}
	}

	private static void lids(GuiGraphicsExtractor g, int w, int h, float k) {
		int cover = Math.round(h / 2F * (1 - k * k));
		g.fill(0, 0, w, cover, 0xE0050510);
		g.fill(0, h - cover, w, h, 0xE0050510);
		g.fill(0, cover, w, cover + 1, 0xFFDFF6FF);
		g.fill(0, h - cover - 1, w, h - cover, 0xFFDFF6FF);
	}

	private static void signs(GuiGraphicsExtractor g, Font font, int w, int h, Watched.Weave weave, float partial) {
		List<Sign> all = weave.jutsu.signs();
		float progress = weave.progress(partial);
		int pitch = 30;
		float left = w / 2F - (all.size() - 1) * pitch / 2F;
		int y = Math.round(h * 0.33F);
		for (int i = 0; i < all.size(); i++) {
			Sign sign = all.get(i);
			boolean current = i == (int) progress;
			float beat = current ? progress - i : 1;
			float size = current ? 13 - 3 * beat : 9;
			int alpha = i > progress ? 0x50 : 0xFF;
			glyph(g, sign, left + i * pitch, y, size, current ? 2.2F : 1.4F, alpha << 24 | (current ? 0xFFFFFF : sign.color & 0xFFFFFF));
			if (current) {
				g.centeredText(font, sign.title, Math.round(left + i * pitch), y + 17, sign.color);
			}
		}
	}

	private static void glyph(GuiGraphicsExtractor g, Sign sign, float x, float y, float size, float width, int color) {
		for (double[] stroke : Glyphs.of(sign)) {
			for (int i = 0; i + 3 < stroke.length; i += 2) {
				float x0 = x + (float) stroke[i] * size;
				float y0 = y - (float) stroke[i + 1] * size;
				float dx = x + (float) stroke[i + 2] * size - x0;
				float dy = y - (float) stroke[i + 3] * size - y0;
				g.pose().pushMatrix();
				g.pose().translate(x0, y0);
				g.pose().rotate((float) Math.atan2(dy, dx));
				g.pose().scale((float) Math.hypot(dx, dy) / 8 + 0.05F, width / 8);
				g.fill(0, -4, 8, 4, color);
				g.pose().popMatrix();
			}
		}
	}

	private static void clash(GuiGraphicsExtractor g, Font font, int w, int h, float now) {
		int wide = 180;
		int x = (w - wide) / 2;
		int y = Math.round(h * 0.7F);
		int mine = ShinobiInput.selected().element().color;
		int split = Math.round(wide * Watched.balance());
		g.fill(x - 2, y - 2, x + wide + 2, y + 10, 0xE0080A18);
		g.fillGradient(x, y, x + split, y + 8, 0xFFFFFFFF, mine);
		g.fillGradient(x + split, y, x + wide, y + 8, 0xFFFF9A7A, 0xFF8A1E30);
		g.fill(x + split - 1, y - 4, x + split + 2, y + 12, 0xFFFFFFFF);
		String call = "CLASH!  Hammer " + ShinobiInput.CAST.getTranslatedKeyMessage().getString();
		float beat = 1.35F + 0.15F * (float) Math.sin(now * 1.4);
		g.pose().pushMatrix();
		g.pose().translate(w / 2F, y - 16);
		g.pose().scale(beat, beat);
		g.centeredText(font, call, 0, -4, 0xFFFFE2A0);
		g.pose().popMatrix();
	}

	private static void intro(GuiGraphicsExtractor g, Font font, int w, int h, float age) {
		float in = Math.min(1, age / 6);
		float out = Math.clamp((INTRO - age) / 10, 0.0F, 1.0F);
		int bar = Math.round(h * 0.11F * in * out);
		g.fill(0, 0, w, bar, 0xFF000000);
		g.fill(0, h - bar, w, h, 0xFF000000);
		if (age < 5) {
			return;
		}
		int alpha = Math.max(8, Math.round(255 * out));
		float slam = 3 + 3 * Math.max(0, 1 - (age - 5) / 4);
		int y = Math.round(h * 0.3F);
		slam *= Math.min(1, w * 0.86F / (3 * font.width(title)));
		int half = Math.round(Math.max(w * 0.32F, Math.min(3, w * 0.86F / font.width(title)) * font.width(title) / 2 + 12) * Math.min(1, (age - 5) / 6));
		g.fill(w / 2 - half, y - 20, w / 2 + half, y + 20, (alpha * 5 / 8) << 24 | 0x080A18);
		g.fill(w / 2 - half, y + 20, w / 2 + half, y + 21, alpha << 24 | tint & 0xFFFFFF);
		g.pose().pushMatrix();
		g.pose().translate(w / 2F, y - 3);
		g.pose().scale(slam, slam);
		g.centeredText(font, title, 0, -4, alpha << 24 | 0xFFFFFF);
		g.pose().popMatrix();
		if (age > 14) {
			g.centeredText(font, line, w / 2, y + 27, alpha << 24 | tint & 0xFFFFFF);
		}
	}

	/** A small moon in one of its four phases. */
	public static void moon(GuiGraphicsExtractor g, int x, int y, int r, int phase, int color) {
		for (int dy = -r; dy <= r; dy++) {
			int half = (int) Math.round(Math.sqrt(r * r - dy * dy + 0.5));
			g.fill(x - half, y + dy, x + half + 1, y + dy + 1, phase == 4 ? color : 0xFF1A2C44);
			int from = switch (phase) {
				case 1 -> Math.round(half * 0.4F);
				case 2 -> 0;
				default -> -half;
			};
			if (phase < 4) {
				g.fill(x + from, y + dy, x + half + 1, y + dy + 1, color);
			} else if (Math.abs(dy) < r - 1) {
				int hole = (int) Math.round(Math.sqrt((r - 1.5) * (r - 1.5) - dy * dy + 0.5));
				g.fill(x - hole, y + dy, x + hole + 1, y + dy + 1, 0xFF0A0A16);
			}
		}
	}
}
