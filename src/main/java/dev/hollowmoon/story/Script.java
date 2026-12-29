package dev.hollowmoon.story;

import dev.hollowmoon.entity.Hollowmaw.Act;
import dev.hollowmoon.world.Plan;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The timetable of the attack, in ticks: where the beast is at each one, and where the camera is. Shared by both sides.
 * All places are counted from the middle of the plaza.
 */
public final class Script {
	/** How much larger the beast is on the night of the attack than when it is fought inside the moon. */
	public static final double GIANT = 2;

	public static final int OPENS = 196;
	public static final int LANDS = 280;
	public static final int ROARS = 312;
	public static final int VOLLEY = 404;
	public static final int SWEEPS = 470;
	private static final int RUNS = 496;
	public static final int CLAWS = 566;
	private static final int LEAPS_WEST = 600;
	public static final int WEST = 640;
	public static final int LEAPS_EAST = 690;
	public static final int EAST = 748;
	public static final int BREATHES = 772;
	public static final int FIRES = 820;
	/** When the breath, sweeping across the roofs, gets to the spire. */
	public static final int CUTS = 862;
	public static final int SPENT = 884;
	public static final int LEAPS_BACK = 908;
	public static final int REACHES = 948;
	public static final int BINDS = 976;
	public static final int SEALED = 1064;
	public static final int DAWN = 1124;
	public static final int END = 1370;

	/** The hole in the sky, above the gate. */
	public static final Vec3 RIFT = new Vec3(0, 175, 178);
	public static final Vec3 SHARD = new Vec3(0, Plan.SHARD_UP, 0);
	/** Where the breath starts, and the part of the spire it cuts through. */
	public static final Vec3 BURNS_FROM = new Vec3(118, 14, -72);
	public static final Vec3 SPIRE = new Vec3(0, 46, -132);

	private static final Vec3 AT_GATE = new Vec3(0, 13, 146);
	private static final Vec3 PLAZA = new Vec3(0, 1, 50);
	private static final Vec3 WESTERN = new Vec3(-86, 7, 20);
	private static final Vec3 EASTERN = new Vec3(86, 7, -8);
	private static final Vec3 SHORE = new Vec3(0, 1, 49);
	private static final float NORTH = 180;

	/** One thing the beast does: from one place to another, in a leap if high is more than 0, turning as it goes. */
	private record Leg(int from, Vec3 start, Vec3 end, double high, float turnFrom, float turnTo, Act act) {
	}

	private static final Leg[] LEGS = {
		new Leg(OPENS, RIFT, AT_GATE, 0, NORTH, NORTH, Act.FALL),
		new Leg(LANDS, AT_GATE, AT_GATE, 0, NORTH, NORTH, Act.STAND),
		new Leg(ROARS, AT_GATE, AT_GATE, 0, NORTH, NORTH, Act.ROAR),
		new Leg(ROARS + 60, AT_GATE, AT_GATE, 0, NORTH, NORTH, Act.STAND),
		new Leg(SWEEPS - 14, AT_GATE, AT_GATE, 0, NORTH, NORTH, Act.SWEEP),
		new Leg(RUNS, AT_GATE, PLAZA, 0, NORTH, NORTH, Act.RUN),
		new Leg(CLAWS - 8, PLAZA, PLAZA, 0, NORTH, NORTH, Act.CLAW),
		new Leg(LEAPS_WEST, PLAZA, WESTERN, 34, toward(PLAZA, WESTERN), toward(PLAZA, WESTERN), Act.RUN),
		new Leg(WEST, WESTERN, WESTERN, 0, toward(PLAZA, WESTERN), toward(WESTERN, EASTERN), Act.CLAW),
		new Leg(LEAPS_EAST, WESTERN, EASTERN, 62, toward(WESTERN, EASTERN), toward(WESTERN, EASTERN), Act.RUN),
		new Leg(EAST, EASTERN, EASTERN, 0, toward(WESTERN, EASTERN), toward(EASTERN, BURNS_FROM) - 360, Act.STAND),
		new Leg(BREATHES, EASTERN, EASTERN, 0, toward(EASTERN, BURNS_FROM), toward(EASTERN, BURNS_FROM), Act.CHARGE),
		new Leg(FIRES, EASTERN, EASTERN, 0, toward(EASTERN, BURNS_FROM), toward(EASTERN, SPIRE), Act.FIRE),
		new Leg(SPENT, EASTERN, EASTERN, 0, toward(EASTERN, SPIRE), toward(EASTERN, SHORE), Act.STAND),
		new Leg(LEAPS_BACK, EASTERN, SHORE, 40, toward(EASTERN, SHORE), NORTH, Act.RUN),
		new Leg(REACHES, SHORE, SHORE, 0, NORTH, NORTH, Act.ROAR),
		new Leg(BINDS, SHORE, new Vec3(0, 34, 0), 0, NORTH, NORTH + 200, Act.BOUND)};

	/** One camera move. The camera glides from one place to the next while its gaze does the same; heed is how far the gaze is drawn to the beast. */
	private record Shot(int from, Vec3 start, Vec3 end, Vec3 lookFrom, Vec3 lookTo, double heed) {
	}

	private static Vec3 v(double x, double y, double z) {
		return new Vec3(x, y, z);
	}

	private static final Shot[] SHOTS = {
		// The whole village, the market, and the thing that hangs over it.
		new Shot(0, v(168, 92, 176), v(104, 62, 158), v(0, 14, 0), v(-6, 22, -30), 0),
		new Shot(76, v(-30, 7, 48), v(-8, 9, 48), v(20, 6, 44), v(6, 34, 6), 0),
		new Shot(134, v(34, 12, 34), v(26, 20, 40), v(0, 44, 0), v(0, 62, 0), 0),
		// It comes.
		new Shot(OPENS - 4, v(-34, 66, 88), v(-28, 58, 100), RIFT, v(0, 90, 160), 0.35),
		new Shot(LANDS - 26, v(-44, 34, 74), v(-40, 32, 80), v(0, 90, 146), v(0, 26, 146), 0.7),
		new Shot(ROARS - 6, v(3, 17, 66), v(2, 23, 82), v(0, 36, 146), v(0, 40, 146), 0),
		// The village fights back, and it does not notice.
		new Shot(VOLLEY - 8, v(58, 38, 92), v(48, 42, 100), v(0, 30, 146), v(0, 32, 144), 0.4),
		new Shot(SWEEPS - 12, v(-70, 54, 116), v(-60, 50, 128), v(0, 18, 140), v(6, 16, 138), 0.3),
		new Shot(RUNS, v(12, 13, 44), v(9, 17, 2), v(0, 20, 100), v(0, 18, 60), 0.8),
		new Shot(CLAWS - 12, v(-58, 36, -4), v(-50, 34, -8), v(0, 14, 48), v(2, 12, 44), 0.4),
		new Shot(LEAPS_WEST - 2, v(-26, 28, -24), v(-34, 34, -30), v(-20, 30, 40), v(-84, 22, 18), 0.8),
		new Shot(WEST + 12, v(-134, 48, 66), v(-128, 44, 60), v(-80, 16, 18), v(-70, 14, 8), 0.4),
		new Shot(LEAPS_EAST - 6, v(26, 20, -32), v(32, 36, -40), v(-60, 24, 16), v(82, 26, -6), 0.92),
		// It burns the north, from one side to the other.
		new Shot(BREATHES - 6, v(98, 31, -72), v(92, 29, -66), v(88, 34, -24), v(88, 33, -24), 0.3),
		new Shot(FIRES + 2, v(-62, 70, -58), v(-78, 78, -64), v(56, 20, -56), v(20, 34, -100), 0),
		new Shot(CUTS + 10, v(-46, 34, -78), v(-54, 40, -72), v(0, 58, -132), v(0, 24, -128), 0),
		// The shard, and the door in it.
		new Shot(LEAPS_BACK - 6, v(62, 30, 88), v(50, 26, 96), v(30, 34, 20), v(0, 42, 24), 0.55),
		new Shot(BINDS - 4, v(-52, 26, 66), v(-70, 46, 84), v(0, 34, 30), v(0, 50, 0), 0.2),
		new Shot(SEALED + 8, v(-120, 104, 104), v(-124, 108, 100), v(0, 30, 0), v(0, 22, 0), 0),
		// Morning.
		new Shot(DAWN - 4, v(-150, 96, 150), v(-40, 64, 128), v(0, 6, 0), v(12, 8, -50), 0),
		new Shot(DAWN + 132, v(-2, 30, 196), v(-3, 16, 152), v(0, 22, 40), v(0, 26, -40), 0)};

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

	/** Height of the ground along the south avenue, with the stairs smoothed out. */
	private static double slope(double z) {
		return 1 + 6 * Math.clamp((z - 54) / 14, 0.0, 1.0) + 6 * Math.clamp((z - 98) / 14, 0.0, 1.0);
	}

	public static Pose pose(double tick) {
		int index = 0;
		while (index + 1 < LEGS.length && LEGS[index + 1].from <= tick) {
			index++;
		}
		Leg leg = LEGS[index];
		int end = index + 1 < LEGS.length ? LEGS[index + 1].from : SEALED;
		if (leg.act == Act.FALL) {
			// Climbs out of the hole, then drops.
			double drop = Math.clamp((tick - (end - 22)) / 22.0, 0.0, 1.0);
			double out = ease(tick, OPENS + 10, end - 22);
			return new Pose(RIFT.add(0, 8 - 26 * out, 0).lerp(AT_GATE, drop * drop), NORTH, Act.FALL, OPENS);
		}
		if (leg.act == Act.BOUND) {
			double pulled = ease(tick, BINDS + 30, SEALED);
			return new Pose(leg.start.lerp(leg.end, pulled * pulled), leg.turnFrom + (float) (pulled * 200), Act.BOUND, BINDS);
		}
		double k = leg.high > 0 ? Math.clamp((tick - leg.from) / (end - leg.from), 0.0, 1.0) : ease(tick, leg.from, end);
		Vec3 at = leg.start.lerp(leg.end, k);
		if (leg.high > 0) {
			// Round the shard, not through it.
			double wide = leg.from == LEAPS_EAST ? 44 * Math.sin(Math.PI * k) : 0;
			at = at.add(0, leg.high * Math.sin(Math.PI * k), wide);
		} else if (leg.from == RUNS) {
			at = new Vec3(at.x, slope(at.z), at.z);
		}
		return new Pose(at, Mth.rotLerp((float) k, leg.turnFrom, leg.turnTo), leg.act, leg.from);
	}

	/** Where its mouth is. */
	public static Vec3 mouth(double tick) {
		Pose pose = pose(tick);
		return pose.at().add(pose.facing().scale(15 * GIANT)).add(0, 13 * GIANT, 0);
	}

	/** How big the beast still is: the shard draws it in. */
	public static float size(double tick) {
		return (float) (GIANT * (tick < BINDS + 30 ? 1 : 1 - 0.94 * Math.pow(ease(tick, BINDS + 30, SEALED), 1.6)));
	}

	/** Where the camera is and what it looks at. */
	public record View(Vec3 at, Vec3 look) {
	}

	public static View camera(double tick) {
		int index = 0;
		while (index + 1 < SHOTS.length && SHOTS[index + 1].from <= tick) {
			index++;
		}
		Shot shot = SHOTS[index];
		int end = index + 1 < SHOTS.length ? SHOTS[index + 1].from : END;
		double k = Math.clamp((tick - shot.from) / (end - shot.from), 0.0, 1.0);
		double smooth = k * k * (3 - 2 * k) * 0.6 + k * 0.4;
		Vec3 look = shot.lookFrom.lerp(shot.lookTo, smooth);
		if (shot.heed > 0) {
			look = look.lerp(pose(tick).at().add(0, 12 * GIANT, 0), shot.heed);
		}
		return new View(shot.start.lerp(shot.end, smooth), look);
	}
}
