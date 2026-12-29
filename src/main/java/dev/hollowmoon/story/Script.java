package dev.hollowmoon.story;

import dev.hollowmoon.entity.Hollowmaw.Act;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The timetable of the attack, in ticks, and where the beast is at each one. Shared by the server, which moves it, and the camera. */
public final class Script {
	public static final int OPENS = 120;
	public static final int LANDS = 196;
	public static final int ROARS = 226;
	public static final int CLAWS = 318;
	public static final int SWEEPS = 356;
	public static final int LEAPT = 412;
	public static final int BREATHES = 436;
	public static final int FIRES = 474;
	public static final int BINDS = 536;
	public static final int SEALED = 610;
	public static final int DAWN = 640;
	public static final int END = 830;

	/** The hole in the sky, above the gate. */
	public static final Vec3 RIFT = new Vec3(0, 74, 50);
	/** The part of the spire the beam hits. */
	public static final Vec3 SPIRE = new Vec3(0, 30, -57);
	private static final Vec3 GATE = new Vec3(0, 9, 50);
	private static final Vec3 WEST = new Vec3(-34, 5, 16);
	private static final Vec3 SHORE = new Vec3(-27, 5, 2);
	private static final Vec3 EAST = new Vec3(33, 5, -4);

	private Script() {
	}

	/** @param since the tick this act began */
	public record Pose(Vec3 at, float yaw, Act act, double since) {
		public Vec3 facing() {
			return Vec3.directionFromRotation(0, yaw);
		}
	}

	private static float toward(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	private static double ease(double tick, int from, int to) {
		double k = Math.clamp((tick - from) / (double) (to - from), 0.0, 1.0);
		return k * k * (3 - 2 * k);
	}

	public static Pose pose(double tick) {
		if (tick < LANDS) {
			// Climbs out of the hole, then drops.
			double drop = Math.clamp((tick - (LANDS - 20)) / 20.0, 0.0, 1.0);
			double out = ease(tick, OPENS + 10, LANDS - 20);
			Vec3 high = RIFT.add(0, 4 - 14 * out, 0);
			return new Pose(high.lerp(GATE, drop * drop), 180, Act.FALL, OPENS);
		}
		if (tick < ROARS + 48) {
			return new Pose(GATE, 180, tick < ROARS ? Act.STAND : Act.ROAR, tick < ROARS ? LANDS : ROARS);
		}
		float westward = toward(GATE, WEST);
		if (tick < CLAWS - 8) {
			double k = ease(tick, ROARS + 48, CLAWS - 8);
			return new Pose(GATE.lerp(WEST, k), Mth.rotLerp((float) Math.min(1, k * 4), 180, westward), Act.RUN, ROARS + 48);
		}
		if (tick < SWEEPS - 14) {
			return new Pose(WEST, westward, Act.CLAW, CLAWS - 8);
		}
		float across = toward(SHORE, EAST);
		if (tick < SWEEPS + 26) {
			double k = ease(tick, SWEEPS - 14, SWEEPS + 10);
			return new Pose(WEST.lerp(SHORE, k), Mth.rotLerp((float) k, westward, across), Act.SWEEP, SWEEPS - 14);
		}
		float north = toward(EAST, SPIRE);
		if (tick < LEAPT) {
			// Over the lake in one jump, around the shard.
			double k = (tick - SWEEPS - 26) / (double) (LEAPT - SWEEPS - 26);
			return new Pose(SHORE.lerp(EAST, k).add(0, 24 * Math.sin(Math.PI * k), 27 * Math.sin(Math.PI * k)), across, Act.RUN, SWEEPS + 26);
		}
		float turn = Mth.rotLerp((float) ease(tick, LEAPT, BREATHES), across, north);
		if (tick < BINDS) {
			boolean spent = tick >= FIRES + 40;
			return new Pose(EAST, turn, tick < BREATHES || spent ? Act.STAND : tick < FIRES ? Act.CHARGE : Act.FIRE, tick < BREATHES ? LEAPT : tick < FIRES ? BREATHES : spent ? FIRES + 20 : FIRES);
		}
		double pulled = ease(tick, BINDS + 28, SEALED);
		return new Pose(EAST.lerp(new Vec3(0, 17, 0), pulled * pulled), turn + (float) (pulled * 160), Act.BOUND, BINDS);
	}

	/** How big the beast still is: the shard draws it in. */
	public static float size(double tick) {
		return tick < BINDS + 28 ? 1 : (float) (1 - 0.92 * Math.pow(ease(tick, BINDS + 28, SEALED), 1.6));
	}
}
