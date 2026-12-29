package dev.hollowmoon.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hollowmoon.client.render.SignPoses;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While signs are being made, both hands come up in place of whatever they held. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsMixin {
	@Shadow
	private void submitMapHand(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidArm arm, PlayerRenderState player) {
		throw new AssertionError();
	}

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void hollowmoon$signs(float partial, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, CallbackInfo info) {
		if (player.avatarRenderState == null || player.avatarRenderState.isInvisible || !SignPoses.weaving(player.avatarRenderState.id)) {
			return;
		}
		for (HumanoidArm arm : HumanoidArm.values()) {
			pose.pushPose();
			SignPoses.placeHand(pose, player.avatarRenderState.id, arm == HumanoidArm.RIGHT ? 1 : -1, partial);
			// Lit by the chakra between them.
			submitMapHand(pose, collector, 0xF000F0, arm, player);
			pose.popPose();
		}
		info.cancel();
	}
}
