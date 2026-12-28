package dev.hollowmoon.progression;

public enum Rank {
	INITIATE("Initiate", 0), LANTERN("Lantern", 120), BLADE("Blade", 450), SHADE("Shade", 1200), ECLIPSE("Eclipse", 3000);

	public final String title;
	public final int xpNeeded;

	Rank(String title, int xpNeeded) {
		this.title = title;
		this.xpNeeded = xpNeeded;
	}

	public static Rank forXp(int xp) {
		Rank best = INITIATE;
		for (Rank rank : values()) {
			if (xp >= rank.xpNeeded) {
				best = rank;
			}
		}
		return best;
	}

	public boolean atLeast(Rank other) {
		return ordinal() >= other.ordinal();
	}
}
