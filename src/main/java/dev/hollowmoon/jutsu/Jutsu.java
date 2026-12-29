package dev.hollowmoon.jutsu;

import dev.hollowmoon.progression.Rank;
import java.util.List;

/** One registered technique. Adding a technique means adding one of these and one client effect. */
public record Jutsu(String id, String title, Element element, Rank rank, float cost, int cooldown, List<Sign> signs, Behavior behavior) {
	private static final int TICKS_PER_SIGN = 3;

	@FunctionalInterface
	public interface Behavior {
		void cast(CastContext context);
	}

	/** Whether no rank teaches it, only its owner, and only after losing. */
	public boolean earned() {
		return id.equals("hollow_breath");
	}

	/** Practised hands are faster: full mastery takes 40% of the first time. */
	public int weaveTicks(int mastery) {
		return Math.max(2, Math.round(signs.size() * TICKS_PER_SIGN * (1 - Math.min(100, mastery) * 0.006F)));
	}
}
