package dev.hollowmoon.world;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.Style;
import dev.hollowmoon.progression.Rank;

/** The five who lead the Ashen Hand. Each one knows where the next is hiding. */
public enum Finger {
	CINDER("Little Cinder", "Fifth Finger of the Ashen Hand", Style.KILN, Rank.LANTERN, 90),
	WEN("Wen the Quiet", "Fourth Finger of the Ashen Hand", Style.MIST, Rank.LANTERN, 120),
	SPLINTER("Old Splinter", "Third Finger of the Ashen Hand", Style.NEEDLE, Rank.BLADE, 160),
	ANVIL("Mother Anvil", "Second Finger of the Ashen Hand", Style.IRON, Rank.BLADE, 210),
	NOBODY("Nobody's Hand", "First Finger of the Ashen Hand", Style.INK, Rank.SHADE, 280);

	public final String title;
	public final String epithet;
	public final Style style;
	public final Rank rank;
	public final int health;

	Finger(String title, String epithet, Style style, Rank rank, int health) {
		this.title = title;
		this.epithet = epithet;
		this.style = style;
		this.rank = rank;
		this.health = health;
	}

	public String key() {
		return "finger_" + ordinal();
	}

	public boolean caught(ShinobiData data) {
		return data.masteryOf(key()) > 0;
	}

	/** Each trail starts where the last one ended. */
	public boolean open(ShinobiData data) {
		return !caught(data) && data.rank().atLeast(rank) && (ordinal() == 0 || values()[ordinal() - 1].caught(data));
	}
}
