package ru.lesforest.item;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import ru.lesforest.LesForest;
import ru.lesforest.block.ModBlocks;

public class ModItems {
	public static final TagKey<Item> CAMPFIRE_FUEL = TagKey.create(Registries.ITEM, LesForest.id("campfire_fuel"));

	public static final Item EMBER = register("ember", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final Item DIARY_PAGE = register("diary_page", DiaryPageItem::new, new Item.Properties());
	public static final Item ECHO_LANTERN = register("echo_lantern", EchoLanternItem::new, new Item.Properties().stacksTo(1));
	public static final Item CAMP_KIT = register("camp_kit", CampKitItem::new, new Item.Properties().stacksTo(1));
	public static final Item ETERNAL_TORCH = register("eternal_torch", Item::new,
			new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -2.4F).rarity(Rarity.RARE));
	public static final Item EXPEDITION_TOKEN = register("expedition_token", ExpeditionTokenItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
	public static final Item FOREST_STEW = register("forest_stew", Item::new,
			new Item.Properties().stacksTo(16)
					.food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build(),
							Consumables.defaultFood()
									.onConsume(new ApplyStatusEffectsConsumeEffect(
											new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 180), 1.0F))
									.build())
					.usingConvertsTo(Items.BOWL));

	public static final ResourceKey<CreativeModeTab> TAB_KEY =
			ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), LesForest.id("main"));

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, LesForest.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, FabricCreativeModeTab.builder()
				.icon(() -> new ItemStack(EMBER))
				.title(Component.translatable("creativeTab.lesforest"))
				.displayItems((params, output) -> {
					output.accept(ModBlocks.CAMP_HEART);
					output.accept(CAMP_KIT);
					output.accept(EMBER);
					output.accept(DIARY_PAGE);
					output.accept(ECHO_LANTERN);
					output.accept(ModBlocks.SNARE);
					output.accept(ETERNAL_TORCH);
					output.accept(FOREST_STEW);
					output.accept(ModBlocks.ROOT_NODE);
					output.accept(EXPEDITION_TOKEN);
				})
				.build());
	}
}
