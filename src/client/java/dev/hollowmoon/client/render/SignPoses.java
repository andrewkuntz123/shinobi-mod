package dev.hollowmoon.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.jutsu.Sign;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.seal.Vessel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;

/** How the arms are held for each sign, on the player model and in the player's own view. */
public final class SignPoses {
	/** Right arm pitch, yaw and roll, then the left arm's. */
	private static final float[][] BODY = {
		{-1.75F, -0.5F, 0, -1.75F, 0.5F, 0}, {-1.25F, -0.75F, 0.25F, -1.0F, 0.75F, -0.25F}, {-1.9F, -0.35F, 0.2F, -1.1F, 0.7F, 0},
		{-1.3F, -0.9F, -0.3F, -1.6F, 0.3F, 0.3F}, {-1.45F, -0.65F, 0.5F, -1.45F, 0.65F, -0.5F}, {-1.05F, -0.55F, 0, -1.9F, 0.55F, 0}};
	/** Spread, height, turn and tilt of each hand in view; the last two flip for the left hand. */
	private static final float[][] VIEW = {
		{0.13F, 0.1F, 0, 18}, {0.02F, -0.02F, 28, -20}, {0.1F, 0.14F, -18, 34}, {-0.04F, 0.04F, 40, 8}, {0.08F, -0.04F, -8, -34}, {0.16F, 0.06F, 20, 0}};

	private SignPoses() {
	}

	public static boolean weaving(int entity) {
		return Watched.weaveOf(entity) != null;
	}

	private static float partial() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	/** Blends quickly into the current sign from the one before it. */
	private static float[] blend(float[][] poses, Watched.Weave weave, float partial) {
		float progress = weave.progress(partial);
		int index = (int) progress;
		Sign now = weave.jutsu.signs().get(index);
		Sign before = weave.jutsu.signs().get(Math.max(0, index - 1));
		float k = Math.min(1, (progress - index) * 2.5F);
		float[] mixed = new float[poses[0].length];
		for (int i = 0; i < mixed.length; i++) {
			mixed[i] = poses[before.ordinal()][i] + (poses[now.ordinal()][i] - poses[before.ordinal()][i]) * k;
		}
		return mixed;
	}

	public static void pose(PlayerModel model, int entity) {
		Integer wall = Watched.walls().get(entity);
		if (wall != null) {
			// One palm on the wall, body low, legs doing the work.
			model.body.xRot = 0.3F;
			model.rightArm.zRot = 1.25F;
			model.leftArm.zRot = -1.25F;
			model.rightArm.xRot = wall == Stride.CLIMB ? -2.5F : -0.4F;
			model.leftArm.xRot = wall == Stride.CLIMB ? -2.2F : -0.4F;
		} else if (Watched.owlOf(entity).stage() == Vessel.LOOSED) {
			// Arms wide: hers are the wings.
			model.rightArm.xRot = 0;
			model.leftArm.xRot = 0;
			model.rightArm.zRot = 1.35F;
			model.leftArm.zRot = -1.35F;
		}
		Watched.Weave weave = Watched.weaveOf(entity);
		if (weave == null) {
			return;
		}
		float[] p = blend(BODY, weave, partial());
		model.rightArm.xRot = p[0];
		model.rightArm.yRot = p[1];
		model.rightArm.zRot = p[2];
		model.leftArm.xRot = p[3];
		model.leftArm.yRot = p[4];
		model.leftArm.zRot = p[5];
	}

	public static void placeHand(PoseStack pose, int entity, int side, float partial) {
		Watched.Weave weave = Watched.weaveOf(entity);
		float[] p = blend(VIEW, weave, partial);
		float progress = weave.progress(partial);
		float snap = 1 - Math.min(1, (progress - (int) progress) * 2.5F);
		pose.translate(side * (p[0] - 0.34F + snap * 0.12F), p[1] + 0.2F, -0.85F);
		pose.rotateDegrees(Axis.ZP, side * p[3]);
		pose.rotateDegrees(Axis.YP, side * p[2]);
		pose.rotateDegrees(Axis.YP, 90);
	}
}
