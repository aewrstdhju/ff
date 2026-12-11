package ru.lesforest.block;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import ru.lesforest.LesForest;

public class ModBlocks {
	public static final Block CAMP_HEART = register("camp_heart", CampHeartBlock::new,
			BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(SoundType.WOOD).noOcclusion()
					.lightLevel(CampHeartBlock::light));
	public static final Block ROOT_NODE = register("root_node", Block::new,
			BlockBehaviour.Properties.of().strength(3.0F, 3.0F).sound(SoundType.WOOD));
	public static final Block FOREST_HEART = register("forest_heart", ForestHeartBlock::new,
			BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(SoundType.WOOD)
					.lightLevel(state -> 6).noLootTable());
	public static final Block SNARE = register("snare", SnareBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F, 0.5F).sound(SoundType.WOOD).noCollision().noOcclusion());
	public static final Block TENT_CANVAS = register("tent_canvas", Block::new,
			BlockBehaviour.Properties.of().strength(0.4F, 0.4F).sound(SoundType.WOOL).noLootTable());

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		BlockItemId id = BlockItemId.create(LesForest.id(name), LesForest.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, id.block(), factory.apply(properties.setId(id.block())));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}

	public static void initialize() {
	}
}
