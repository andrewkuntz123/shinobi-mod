package dev.hollowmoon.mission;

import dev.hollowmoon.progression.Rank;
import java.util.List;

public record Mission(String id, String title, String brief, Grade grade, Goal goal, int amount) {
	public enum Goal { SLAY, PRACTICE, SCOUT }

	public enum Grade {
		PAPER("Paper", Rank.INITIATE, 40, 0xFFE8DCC0), INK("Ink", Rank.LANTERN, 90, 0xFF8FA2FF),
		SILVER("Silver", Rank.BLADE, 190, 0xFFE8FFF8), MOON("Moon", Rank.SHADE, 420, 0xFFFFD27A);

		public final String title;
		public final Rank rank;
		public final int xp;
		public final int color;

		Grade(String title, Rank rank, int xp, int color) {
			this.title = title;
			this.rank = rank;
			this.xp = xp;
			this.color = color;
		}
	}

	public static final List<Mission> ALL = List.of(
		new Mission("lamplighter", "The Lamplighter's Round", "Clear 4 monsters from the road.", Grade.PAPER, Goal.SLAY, 4),
		new Mission("first_forms", "First Forms", "Cast techniques 10 times.", Grade.PAPER, Goal.PRACTICE, 10),
		new Mission("far_signal", "A Far Signal", "Scout 300 blocks from here.", Grade.INK, Goal.SCOUT, 300),
		new Mission("ash_tracks", "Tracks in the Ash", "Hunt down 12 monsters.", Grade.INK, Goal.SLAY, 12),
		new Mission("quiet_border", "The Quiet Border", "Patrol 900 blocks from here.", Grade.SILVER, Goal.SCOUT, 900),
		new Mission("long_night", "One Long Night", "Defeat 30 monsters.", Grade.SILVER, Goal.SLAY, 30),
		new Mission("falling_sky", "What Fell From the Sky", "Defeat 60 monsters.", Grade.MOON, Goal.SLAY, 60));

	public static Mission get(String id) {
		return ALL.stream().filter(mission -> mission.id.equals(id)).findFirst().orElse(null);
	}
}
