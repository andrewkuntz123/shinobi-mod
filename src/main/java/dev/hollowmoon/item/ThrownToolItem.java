package dev.hollowmoon.item;

import dev.hollowmoon.entity.ThrownTool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ThrownToolItem extends Item {
	public ThrownToolItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server) {
			boolean sliver = stack.is(ModItems.MOON_SLIVER);
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, sliver ? 1.7F : 0.7F);
			Projectile.spawnProjectileFromRotation(ThrownTool::new, server, stack, player, 0, sliver ? 2.6F : 1.1F, 0.4F);
			player.getCooldowns().addCooldown(stack, sliver ? 5 : 40);
		}
		if (player instanceof net.minecraft.server.level.ServerPlayer thrower) {
			dev.hollowmoon.tutorial.Lesson.TOOL.done(thrower);
		}
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
