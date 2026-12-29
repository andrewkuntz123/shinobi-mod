package dev.hollowmoon.moon;

import dev.hollowmoon.world.Mason;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the inside of the moon is made of: a dark sea of stone with light in its cracks, six pale pillars, and a broken rim. */
final class Arena {
	private static final int TOP = InnerMoon.FLOOR - 1;
	private static final int CLEAR = 22;

	private Arena() {
	}

	/** Puts the whole place right, a strip at a time. What already fits is left alone. */
	static List<Runnable> steps(ServerLevel level) {
		Mason mason = new Mason(level);
		List<Runnable> steps = new ArrayList<>();
		for (int x = -InnerMoon.RADIUS; x <= InnerMoon.RADIUS; x++) {
			int column = x;
			steps.add(() -> strip(mason, column));
		}
		for (int i = 0; i < 30; i++) {
			int spike = i;
			steps.add(() -> rim(mason, spike));
		}
		for (int i = 0; i < 12; i++) {
			int rock = i;
			steps.add(() -> rock(mason, rock));
		}
		for (int i = 0; i < InnerMoon.PILLARS; i++) {
			int which = i;
			steps.add(() -> pillar(level, which, true));
		}
		return steps;
	}

	private static double noise(int x, int z) {
		return Math.sin(x * 0.31 + Math.sin(z * 0.17) * 2) + Math.sin(z * 0.27 - Math.cos(x * 0.13) * 2.4) + 0.5 * Math.sin((x + z) * 0.71);
	}

	private static void strip(Mason mason, int x) {
		int radius = InnerMoon.RADIUS;
		for (int z = -radius; z <= radius; z++) {
			double r = Math.hypot(x, z);
			if (r > radius) {
				continue;
			}
			for (int h = 1; h <= CLEAR; h++) {
				mason.set(x, TOP + h, z, Blocks.AIR);
			}
			mason.set(x, TOP, z, ground(x, z, r));
			int depth = 2 + (int) Math.round(15 * Math.sqrt(1 - r * r / (radius * radius + 1.0)) + 1.5 * noise(x * 2, z * 2));
			for (int d = 1; d <= depth; d++) {
				mason.set(x, TOP - d, z, d > depth - 2 && noise(z, x) > 0.9 ? Blocks.CALCITE : Blocks.SMOOTH_BASALT);
			}
		}
	}

	private static Block ground(int x, int z, double r) {
		double turn = Math.atan2(z, x);
		// The broken ring again, twice, each with its own gap.
		boolean inner = Math.abs(r - 13) < 0.55 && !(turn > 0.4 && turn < 1.2);
		boolean outer = Math.abs(r - 34) < 0.55 && !(turn > -2.3 && turn < -1.7);
		double crack = Math.abs(Math.sin(turn * 2.5 + Math.sin(r * 0.33) * 0.55)) * r;
		if (inner || outer || r > 15 && r < 43 && crack < 0.45 || r < 2.2) {
			return Blocks.PEARLESCENT_FROGLIGHT;
		}
		if (r > 14 && crack < 1.3) {
			return Blocks.CRYING_OBSIDIAN;
		}
		double n = noise(x, z);
		return n > 1.1 ? Blocks.TUFF : n > 0.2 ? Blocks.DEEPSLATE : n > -1 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE;
	}

	/** Teeth of pale stone all round the edge, lowest where people come in. */
	private static void rim(Mason mason, int i) {
		double a = i * Math.TAU / 30;
		double south = Math.abs(Math.IEEEremainder(a - Math.PI / 2, Math.TAU));
		int high = south < 0.35 ? 1 : 4 + (i * 7) % 9;
		double lean = 0.18 + 0.05 * (i % 4);
		for (int h = -3; h <= high; h++) {
			double wide = 1.9 * (1 - (h + 3.0) / (high + 4.0)) + 0.35;
			double out = InnerMoon.RADIUS - 0.6 + Math.max(0, h) * lean;
			blob(mason, Math.cos(a) * out, TOP + h, Math.sin(a) * out, wide, null);
		}
	}

	/** Pale stone with veins of violet and light that run through it at a slant. */
	private static Block crystal(int x, int y, int z) {
		double vein = Math.sin(x * 0.9 + y * 0.45 + Math.sin(z * 0.8)) + Math.sin(z * 0.8 - y * 0.5 + Math.sin(x * 0.6) * 1.3);
		return Math.abs(vein) < 0.13 ? Blocks.PEARLESCENT_FROGLIGHT : vein > 0.95 ? Blocks.AMETHYST_BLOCK : vein < -1.5 ? Blocks.SMOOTH_BASALT : Blocks.CALCITE;
	}

	/** One round slice. Without a block of its own it is crystal. */
	private static void blob(Mason mason, double x, int y, double z, double wide, Block block) {
		for (int bx = (int) Math.floor(x - wide); bx <= Math.ceil(x + wide); bx++) {
			for (int bz = (int) Math.floor(z - wide); bz <= Math.ceil(z + wide); bz++) {
				if (Math.hypot(bx - x, bz - z) <= wide) {
					mason.set(bx, y, bz, block == null ? crystal(bx, y, bz) : block);
				}
			}
		}
	}

	/** Pieces that broke off long ago and never came down. */
	private static void rock(Mason mason, int i) {
		double a = i * Math.TAU / 12 + 0.2 * (i % 3);
		double far = 62 + (i * 11) % 17;
		int y = TOP + 4 + (i * 17) % 38;
		int size = 3 + i % 4;
		for (int h = -size * 2; h <= size; h++) {
			double wide = size * Math.sqrt(Math.max(0, 1 - Math.pow(h / (h < 0 ? size * 2.0 : size), 2)));
			blob(mason, Math.cos(a) * far, y + h, Math.sin(a) * far, wide, null);
		}
	}

	/** One pillar: a splinter of the same stone the shard is made of, wide enough to stand behind. */
	static void pillar(ServerLevel level, int i, boolean stands) {
		Mason mason = new Mason(level);
		Vec3 at = InnerMoon.pillar(i);
		int high = 13 + (i * 5) % 6;
		for (int h = 1; h <= high; h++) {
			double wide = 2.5 * Math.pow(1 - (h - 1) / (double) high, 0.55) + 0.3;
			double tilt = h * 0.06 * (i % 2 == 0 ? 1 : -1);
			Block block = stands ? null : Blocks.AIR;
			blob(mason, at.x - 0.5 + tilt, TOP + h, at.z - 0.5, wide, block);
		}
	}
}
