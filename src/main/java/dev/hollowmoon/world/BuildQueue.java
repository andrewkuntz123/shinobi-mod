package dev.hollowmoon.world;

import dev.hollowmoon.HollowMoon;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;

/** Spreads large builds over many ticks. Each tick spends only a small, fixed slice of time. */
public final class BuildQueue {
	private static final long BUDGET_NANOS = 22_000_000L;
	/** While everyone is looking at a black screen, the server may take its time over a tick. */
	private static final long HURRIED_NANOS = 90_000_000L;
	private static final Deque<Runnable> STEPS = new ArrayDeque<>();
	private static boolean rest;
	private static boolean hurried;
	private static boolean closing;
	private static int done;
	private static double waited;

	private BuildQueue() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long end = System.nanoTime() + (hurried ? HURRIED_NANOS : BUDGET_NANOS);
			rest = false;
			while (!rest && !STEPS.isEmpty() && System.nanoTime() < end) {
				runNext();
			}
			if (STEPS.isEmpty()) {
				done = 0;
				waited = 0;
			}
		});
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			closing = false;
			// Steps belong to the world they were made for.
			STEPS.clear();
		});
		// A half-built village would never be finished later, so complete it before the world closes.
		// This comes after everything else that ends with the world, because that may still have something to build.
		Identifier last = HollowMoon.id("last");
		ServerLifecycleEvents.SERVER_STOPPING.addPhaseOrdering(Event.DEFAULT_PHASE, last);
		ServerLifecycleEvents.SERVER_STOPPING.register(last, server -> {
			closing = true;
			hurried = false;
			while (!STEPS.isEmpty()) {
				runNext();
			}
			done = 0;
			waited = 0;
		});
	}

	private static void runNext() {
		try {
			done++;
			STEPS.poll().run();
		} catch (RuntimeException e) {
			HollowMoon.LOGGER.error("A building step failed", e);
		}
	}

	public static void add(Runnable step) {
		STEPS.add(step);
	}

	/** A step that is the last of its tick, so that work can be watched. */
	public static void addSlowly(Runnable step) {
		STEPS.add(slow(step));
	}

	/** Puts a step in front of everything else that is waiting. */
	static void next(Runnable step) {
		STEPS.addFirst(step);
	}

	static void nextSlowly(Runnable step) {
		STEPS.addFirst(slow(step));
	}

	private static Runnable slow(Runnable step) {
		return () -> {
			rest = true;
			step.run();
		};
	}

	/** Holds everything behind it until something reaches 1. When the world is closing nothing is waited for. */
	static void addWait(DoubleSupplier ready) {
		STEPS.add(new Runnable() {
			@Override
			public void run() {
				waited = closing ? 1 : ready.getAsDouble();
				if (waited < 1) {
					rest = true;
					done--;
					STEPS.addFirst(this);
				}
			}
		});
	}

	public static void hurry(boolean on) {
		hurried = on;
	}

	public static boolean isIdle() {
		return STEPS.isEmpty();
	}

	/** How much of the current work is done, from 0 to 1. Loading the land counts for half. */
	public static double progress() {
		return STEPS.isEmpty() ? 1 : waited * 0.5 + 0.5 * done / (done + STEPS.size());
	}
}
