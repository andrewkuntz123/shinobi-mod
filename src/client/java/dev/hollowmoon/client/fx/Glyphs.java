package dev.hollowmoon.client.fx;

import dev.hollowmoon.jutsu.Sign;
import java.util.EnumMap;
import java.util.Map;

/** Brush marks for the six signs: strokes of x, y pairs in a square from -1 to 1, with y up. */
public final class Glyphs {
	private static final Map<Sign, double[][]> STROKES = new EnumMap<>(Map.of(
		Sign.FLAME, new double[][] {{-0.6, -0.7, -0.22, 0.05, -0.5, 0.6}, {0, -0.85, 0, 0.95}, {0.6, -0.7, 0.22, 0.05, 0.5, 0.6}},
		Sign.WAVE, new double[][] {{-0.9, 0.3, -0.45, 0.68, 0, 0.3, 0.45, 0.68, 0.9, 0.3}, {-0.9, -0.45, -0.45, -0.07, 0, -0.45, 0.45, -0.07, 0.9, -0.45}},
		Sign.SPARK, new double[][] {{0.25, 0.95, -0.4, 0.08, 0.36, 0.08, -0.22, -0.95}, {-0.85, -0.5, -0.5, -0.5}, {0.5, 0.5, 0.85, 0.5}},
		Sign.FEATHER, new double[][] {{-0.62, -0.85, 0.62, 0.85}, {-0.25, -0.34, 0.4, -0.42}, {0.08, 0.11, 0.75, 0.05}, {-0.25, -0.34, -0.55, 0.2}, {0.08, 0.11, -0.2, 0.68}},
		Sign.PEAK, new double[][] {{-0.92, -0.5, -0.22, 0.8, 0.14, 0.12, 0.42, 0.52, 0.92, -0.5}, {-0.92, -0.82, 0.92, -0.82}},
		Sign.MOON, new double[][] {arc(0, 0, 0.88, 50, 330), arc(0.34, 0.12, 0.52, 95, 285)}));

	private Glyphs() {
	}

	private static double[] arc(double cx, double cy, double r, int from, int to) {
		double[] points = new double[26];
		for (int i = 0; i < 13; i++) {
			double a = Math.toRadians(from + (to - from) * i / 12.0);
			points[i * 2] = cx + Math.cos(a) * r;
			points[i * 2 + 1] = cy + Math.sin(a) * r;
		}
		return points;
	}

	public static double[][] of(Sign sign) {
		return STROKES.get(sign);
	}
}
