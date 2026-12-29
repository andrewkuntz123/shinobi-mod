package dev.hollowmoon.entity;

import java.util.List;

/** The five schools a rival can fight in, and who teaches them. */
public enum Style {
	MIST("Mistblade", 0xFF6FD9E8), NEEDLE("Needlecaller", 0xFFC9A6FF), IRON("Ironflower", 0xFFD98C6A), KILN("Kilnbreather", 0xFFFF9A3D), INK("Inkhand", 0xFFB9BCD8);

	public final String title;
	public final int color;

	Style(String title, int color) {
		this.title = title;
		this.color = color;
	}

	/** Villages that would like Tsukikage to be smaller. */
	public enum Village {
		SHIOSATO("Shiosato", "the salt village", MIST, NEEDLE), TETSUHANA("Tetsuhana", "the iron orchard", IRON, KILN);

		public final String title;
		public final String epithet;
		public final List<Style> styles;

		Village(String title, String epithet, Style... styles) {
			this.title = title;
			this.epithet = epithet;
			this.styles = List.of(styles);
		}
	}

	public static Style byName(String name) {
		for (Style style : values()) {
			if (style.name().equals(name)) {
				return style;
			}
		}
		return MIST;
	}
}
