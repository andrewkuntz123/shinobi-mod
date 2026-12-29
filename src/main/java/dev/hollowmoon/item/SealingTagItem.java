package dev.hollowmoon.item;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Seals Nagihane inside whoever uses it. There is no tag that takes her out again. */
public final class SealingTagItem extends Item {
	public SealingTagItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (!(user instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}
		if (!ShinobiData.of(player).rank().atLeast(Rank.LANTERN)) {
			player.sendSystemMessage(Component.literal("Something on the other side of the paper laughs. Return as a Lantern.").withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		}
		if (!Vessel.bind(player)) {
			player.sendSystemMessage(Component.literal("There is already an owl in there.").withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		}
		player.getItemInHand(hand).consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
