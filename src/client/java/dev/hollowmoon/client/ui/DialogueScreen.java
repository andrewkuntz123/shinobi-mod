package dev.hollowmoon.client.ui;

import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.world.Chapter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Conversation panel along the bottom of the screen, with one offer at most. */
public final class DialogueScreen extends Screen {
	private static final int W = 330;
	private static final int H = 74;
	private final Role role;
	private final String line;
	private int age;

	public DialogueScreen(Role role, int line) {
		super(Component.literal(role.title));
		this.role = role;
		this.line = role.lines.get(Math.floorMod(line, role.lines.size()));
	}

	private static boolean rebuilding() {
		return Chapter.at(Watched.stage()) != null;
	}

	private String offer() {
		return switch (role.service) {
			case MISSIONS -> rebuilding() ? "Help rebuild the village" : "Ask for work";
			case TECHNIQUES -> "Study techniques";
			case HEAL -> "Mend my wounds";
			case FOOD -> "One bowl, one egg";
			case SEAL -> "Read the struck name (final boss)";
			case SQUAD -> "Ask for a squad, or a lesson";
			case EXAM -> "Sit the promotion exam";
			case NONE -> null;
		};
	}

	@Override
	public void tick() {
		age++;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		int x = (width - W) / 2;
		int y = height - H - 14;
		g.fillGradient(x, y, x + W, y + H, 0xE80B0D20, 0xF0181438);
		g.fill(x, y, x + W, y + 1, 0xFFFFD27A);
		g.text(font, role.title, x + 12, y + 9, 0xFFFFD27A);
		int row = y + 24;
		String shown = line.substring(0, Math.min(line.length(), age * 2));
		for (FormattedCharSequence part : font.split(Component.literal(shown), W - 24)) {
			g.text(font, part, x + 12, row, 0xFFDCE4FF);
			row += 11;
		}
		g.text(font, "Farewell", x + W - 12 - font.width("Farewell"), y + H - 15, 0xFF7C84A8);
		if (offer() != null) {
			g.text(font, "> " + offer(), x + 12, y + H - 15, 0xFF7CFFD0);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int x = (width - W) / 2;
		int y = height - 14 - 20;
		if (event.y() < y || event.y() > y + 20 || event.x() < x || event.x() > x + W) {
			return super.mouseClicked(event, doubleClick);
		}
		if (event.x() > x + W / 2.0 || offer() == null) {
			onClose();
			return true;
		}
		switch (role.service) {
			case MISSIONS -> minecraft.gui.setScreen(new ScrollScreen(rebuilding() ? ScrollScreen.Tab.VILLAGE : ScrollScreen.Tab.MISSIONS));
			case TECHNIQUES -> minecraft.gui.setScreen(new ScrollScreen(ScrollScreen.Tab.TECHNIQUES));
			default -> {
				if (ClientPlayNetworking.canSend(Payloads.Choose.TYPE)) {
					ClientPlayNetworking.send(new Payloads.Choose("service", role.service.name()));
				}
				onClose();
			}
		}
		return true;
	}
}
