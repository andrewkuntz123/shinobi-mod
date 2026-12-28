package dev.hollowmoon.jutsu;

import dev.hollowmoon.progression.Rank;

/** One registered technique. Adding a technique means adding one of these and one client effect. */
public record Jutsu(String id, String title, Element element, Rank rank, float cost, int cooldown, Behavior behavior) {
	@FunctionalInterface
	public interface Behavior {
		void cast(CastContext context);
	}
}
