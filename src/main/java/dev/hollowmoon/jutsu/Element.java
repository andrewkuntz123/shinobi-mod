package dev.hollowmoon.jutsu;

public enum Element {
	EMBER(0xFFFFA63D), TIDE(0xFF3DD6C8), VOLT(0xFFB285FF), GALE(0xFF7CFFD0), STONE(0xFFE0A64B), HOLLOW(0xFFDCE4FF);

	public final int color;

	Element(int color) {
		this.color = color;
	}
}
