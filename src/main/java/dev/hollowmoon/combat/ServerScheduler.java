package dev.hollowmoon.combat;

import dev.hollowmoon.HollowMoon;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Runs technique beats a few ticks later so damage lands exactly when the visual does. */
public final class ServerScheduler {
	private static final List<Task> TASKS = new ArrayList<>();

	private ServerScheduler() {
	}

	private static final class Task {
		int ticks;
		final Runnable action;

		Task(int ticks, Runnable action) {
			this.ticks = ticks;
			this.action = action;
		}
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			List<Task> due = new ArrayList<>();
			TASKS.removeIf(task -> --task.ticks <= 0 && due.add(task));
			for (Task task : due) {
				try {
					task.action.run();
				} catch (RuntimeException e) {
					HollowMoon.LOGGER.error("A technique step failed", e);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TASKS.clear());
	}

	public static void after(int ticks, Runnable action) {
		TASKS.add(new Task(ticks, action));
	}
}
