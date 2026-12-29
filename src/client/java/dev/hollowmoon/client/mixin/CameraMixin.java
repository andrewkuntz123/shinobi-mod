package dev.hollowmoon.client.mixin;

import dev.hollowmoon.client.fx.ScreenShake;
import dev.hollowmoon.client.story.Theater;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	public abstract float xRot();

	@Shadow
	public abstract float yRot();

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void hollowmoon$shake(float partialTicks, CallbackInfo info) {
		if (Theater.playing()) {
			Theater.View view = Theater.view(partialTicks);
			setPosition(view.at());
			setRotation(view.yaw(), view.pitch());
		}
		double time = System.nanoTime() / 1.0e9;
		float yaw = ScreenShake.angle(time, 0);
		float pitch = ScreenShake.angle(time, 1);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot() + yaw, xRot() + pitch);
		}
	}
}
