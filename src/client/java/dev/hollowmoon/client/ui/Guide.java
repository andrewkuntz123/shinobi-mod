package dev.hollowmoon.client.ui;

import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.tutorial.Lesson;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Puts the player's own keys into the lesson texts. */
public final class Guide {
	private Guide() {
	}

	public static String text(Lesson lesson) {
		String text = lesson.text;
		text = put(text, "{scroll}", ShinobiInput.SCROLL);
		text = put(text, "{cast}", ShinobiInput.CAST);
		text = put(text, "{next}", ShinobiInput.NEXT);
		text = put(text, "{bloodline}", ShinobiInput.BLOODLINE);
		text = put(text, "{dash}", ShinobiInput.DASH);
		text = put(text, "{guard}", ShinobiInput.GUARD);
		text = put(text, "{swap}", ShinobiInput.SWAP);
		text = put(text, "{unseal}", ShinobiInput.UNSEAL);
		return put(text, "{use}", Minecraft.getInstance().options.keyUse);
	}

	/** The first sentence, which says what to press. */
	public static String brief(Lesson lesson) {
		String text = text(lesson);
		int end = text.indexOf(". ");
		return end < 0 ? text : text.substring(0, end + 1);
	}

	private static String put(String text, String slot, KeyMapping key) {
		return text.replace(slot, key.getTranslatedKeyMessage().getString());
	}
}
