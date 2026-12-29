package dev.hollowmoon.jutsu;

/** The six hand signs of Tsukikage. A technique is a short sentence written with them. */
public enum Sign {
	FLAME("Flame", 0xFFFFA63D), WAVE("Wave", 0xFF3DD6C8), SPARK("Spark", 0xFFB285FF),
	FEATHER("Feather", 0xFF7CFFD0), PEAK("Peak", 0xFFE0A64B), MOON("Moon", 0xFFDCE4FF);

	public final String title;
	public final int color;

	Sign(String title, int color) {
		this.title = title;
		this.color = color;
	}
}
