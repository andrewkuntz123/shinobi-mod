package dev.hollowmoon.world;

import dev.hollowmoon.HollowMoon;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Spreads large builds over many ticks. Each tick spends only a small, fixed slice of time. */
public final class BuildQueue {
	private static final long BUDGET_NANOS = 22_000_000L;
	private static final Deque<Runnable> STEPS = new ArrayDeque<>();

	private BuildQueue() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long end = System.nanoTime() + BUDGET_NANOS;
			while (!STEPS.isEmpty() && System.nanoTime() < end) {
				runNext();
			}
		});
		// A half-built village would never be finished later, so complete it before the world closes.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			while (!STEPS.isEmpty()) {
				runNext();
			}
		});
	}

	private static void runNext() {
		try {
			STEPS.poll().run();
		} catch (RuntimeException e) {
			HollowMoon.LOGGER.error("A building step failed", e);
		}
	}

	public static void add(Runnable step) {
		STEPS.add(step);
	}

	public static boolean isIdle() {
		return STEPS.isEmpty();
	}
}
