package dev.hollowmoon.client.mixin;

import dev.hollowmoon.client.fx.ScreenShake;
import net.minecraft.client.Camera;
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
	public abstract float xRot();

	@Shadow
	public abstract float yRot();

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void hollowmoon$shake(float partialTicks, CallbackInfo info) {
		double time = System.nanoTime() / 1.0e9;
		float yaw = ScreenShake.angle(time, 0);
		float pitch = ScreenShake.angle(time, 1);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot() + yaw, xRot() + pitch);
		}
	}
}
