package dev.hollowmoon.mixin;

import dev.hollowmoon.movement.Stride;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a player with chakra stand on still water, through the same rule Minecraft uses for striders on lava. */
@Mixin(LivingEntity.class)
abstract class WaterStandingMixin {
	@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
	private void hollowmoon$tread(FluidState fluid, CallbackInfoReturnable<Boolean> info) {
		if ((Object) this instanceof Player player && fluid.is(FluidTags.WATER) && Stride.treads(player)) {
			info.setReturnValue(true);
		}
	}

	@Inject(method = "getLiquidCollisionShape", at = @At("HEAD"), cancellable = true)
	private void hollowmoon$surface(CallbackInfoReturnable<VoxelShape> info) {
		if ((Object) this instanceof Player player && Stride.treads(player)) {
			info.setReturnValue(Stride.SURFACE);
		}
	}
}
