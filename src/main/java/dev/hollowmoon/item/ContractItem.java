package dev.hollowmoon.item;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Rank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Signing it binds one beast to the player. A new contract replaces the old one. */
public final class ContractItem extends Item {
	private final String beast;

	public ContractItem(Item.Properties properties, String beast) {
		super(properties);
		this.beast = beast;
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (!(user instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		ShinobiData data = ShinobiData.of(player);
		Component name = ModEntities.beast(beast).getDescription();
		if (!data.rank().atLeast(Rank.BLADE)) {
			player.sendSystemMessage(Component.literal("The ink will not hold. Return as a Blade.").withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		}
		if (data.contract().equals(beast)) {
			player.sendSystemMessage(Component.literal("Your name is already on this scroll.").withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		}
		data.withContract(beast).save(player);
		stack.consume(1, player);
		Payloads.broadcast(player.level(), "contract", player.position(), Vec3.ZERO);
		player.sendSystemMessage(Component.literal("You have signed with ").append(name).append(". Cast Beast Call to summon it.").withStyle(ChatFormatting.GOLD));
		return InteractionResult.SUCCESS;
	}
}
