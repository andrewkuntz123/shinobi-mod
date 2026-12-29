package dev.hollowmoon.item;

import dev.hollowmoon.HollowMoon;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;

public final class ModItems {
	private static final ToolMaterial MOONSTEEL_TIER = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 8, 3.5F, 18,
		TagKey.create(Registries.ITEM, HollowMoon.id("moonsteel")));
	public static final Item MOONSTEEL = register("moonsteel_ingot", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final Item MOON_SLIVER = register("moon_sliver", ThrownToolItem::new, new Item.Properties().stacksTo(64));
	public static final Item INK_BOMB = register("ink_bomb", ThrownToolItem::new, new Item.Properties().stacksTo(16));
	public static final Item CRESCENT_BLADE = register("crescent_blade", Item::new, new Item.Properties().sword(MOONSTEEL_TIER, 3, -2.2F).rarity(Rarity.RARE));

	public static final Item PANGOLIN_CONTRACT = register("pangolin_contract", properties -> new ContractItem(properties, "gate_pangolin"), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	public static final Item MOTH_CONTRACT = register("moth_contract", properties -> new ContractItem(properties, "lantern_moth"), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	public static final Item SEALING_TAG = register("sealing_tag", SealingTagItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, HollowMoon.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, HollowMoon.id("tools"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.hollowmoon.tools")).icon(() -> new ItemStack(CRESCENT_BLADE))
			.displayItems((parameters, output) -> {
				output.accept(CRESCENT_BLADE);
				output.accept(MOON_SLIVER);
				output.accept(INK_BOMB);
				output.accept(MOONSTEEL);
				output.accept(PANGOLIN_CONTRACT);
				output.accept(MOTH_CONTRACT);
				output.accept(SEALING_TAG);
			}).build());
	}

	/** What a clan hands to someone who has just joined. */
	public static void giveStarterKit(ServerPlayer player) {
		player.getInventory().placeItemBackInInventory(new ItemStack(MOON_SLIVER, 24), Prediction.SERVER_ONLY);
		player.getInventory().placeItemBackInInventory(new ItemStack(INK_BOMB, 4), Prediction.SERVER_ONLY);
	}
}
