package dev.hollowmoon.client.input;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.network.Payloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Wall running and tree leaping for the local player. The keys are the ordinary ones: forward, jump and sprint. */
public final class Footwork {
	private static final int LONGEST = 50;
	private static final double REACH = 0.3;
	private static int mode;
	private static int ticks;
	private static int rest;
	private static boolean jumpHeld;
	private static int leaping;

	private Footwork() {
	}

	public static void init() {
		ClientTickEvents.START_CLIENT_TICK.register(Footwork::tick);
	}

	public static int mode() {
		return mode;
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.isPaused()) {
			mode = Stride.NONE;
			return;
		}
		boolean jump = client.options.keyJump.isDown();
		boolean pressed = jump && !jumpHeld;
		jumpHeld = jump;
		if (rest > 0) {
			rest--;
		}
		if (player.onGround()) {
			ticks = 0;
		}
		float chakra = ShinobiData.of(player).chakra();
		Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
		leap(client, player, chakra, look, jump);
		boolean free = !player.onGround() && !player.getAbilities().flying && !player.isPassenger() && !player.isInWater() && !player.isFallFlying()
			&& !player.isSpectator() && client.options.keyUp.isDown() && chakra >= 2 && rest == 0 && ticks < LONGEST;
		int next = Stride.NONE;
		if (free) {
			Vec3 side = new Vec3(-look.z, 0, look.x);
			if (jump && touches(player, look)) {
				next = Stride.CLIMB;
				player.setDeltaMovement(look.x * 0.08, 0.36, look.z * 0.08);
			} else if (player.isSprinting()) {
				double wall = touches(player, side) ? 1 : touches(player, side.scale(-1)) ? -1 : 0;
				if (wall != 0) {
					next = run(player, look, side.scale(wall), pressed);
				}
			}
		}
		if (next != Stride.NONE) {
			ticks++;
		}
		if (next != mode) {
			mode = next;
			send(next);
		}
	}

	private static int run(LocalPlayer player, Vec3 look, Vec3 wall, boolean pressed) {
		if (pressed) {
			// Kick off: away from the wall and onward.
			player.setDeltaMovement(look.scale(0.55).subtract(wall.scale(0.5)).add(0, 0.55, 0));
			rest = 6;
			ticks = 0;
			return Stride.NONE;
		}
		// Walls in this world are square, so the way along one is whichever axis the wall is not on.
		Vec3 along = Math.abs(wall.x) > Math.abs(wall.z) ? new Vec3(0, 0, Math.signum(look.z)) : new Vec3(Math.signum(look.x), 0, 0);
		Vec3 press = Math.abs(wall.x) > Math.abs(wall.z) ? new Vec3(Math.signum(wall.x), 0, 0) : new Vec3(0, 0, Math.signum(wall.z));
		player.setDeltaMovement(along.scale(0.43).add(press.scale(0.05)).add(0, 0.09 - ticks * 0.0028, 0));
		return Stride.RUN;
	}

	/** Sprint and jump from bark or leaves, and the next branch is suddenly much closer. */
	private static void leap(Minecraft client, LocalPlayer player, float chakra, Vec3 look, boolean jump) {
		if (leaping == 0 && jump && player.onGround() && player.isSprinting() && chakra >= Stride.LEAP_COST && Stride.onBranch(player.level(), player.blockPosition())) {
			// The first tick belongs to Minecraft's own jump, and to the friction of the ground.
			leaping = 1;
			send(Stride.LEAP);
			return;
		}
		if (leaping == 1) {
			leaping = 2;
			rest = 8;
			player.setDeltaMovement(look.scale(1.15).add(0, 0.62, 0));
		} else if (leaping == 2 && player.onGround()) {
			leaping = 0;
		}
	}

	private static boolean touches(LocalPlayer player, Vec3 way) {
		return !player.level().noCollision(player, player.getBoundingBox().deflate(0, 0.3, 0).move(way.scale(REACH)));
	}

	private static void send(int step) {
		if (ClientPlayNetworking.canSend(Payloads.Step.TYPE)) {
			ClientPlayNetworking.send(new Payloads.Step(step));
		}
	}
}
