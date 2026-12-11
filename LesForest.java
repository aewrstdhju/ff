package ru.lesforest;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import ru.lesforest.block.ModBlocks;
import ru.lesforest.entity.ModEntities;
import ru.lesforest.item.ModItems;
import ru.lesforest.world.ForestCommands;
import ru.lesforest.world.ForestManager;

public class LesForest implements ModInitializer {
	public static final String MOD_ID = "lesforest";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.initialize();
		ModEntities.initialize();
		ModItems.initialize();
		ForestCommands.initialize();

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == Level.OVERWORLD) {
				ForestManager.tick(level);
			}
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && state.is(ModBlocks.ROOT_NODE)) {
				ForestManager.onRootNodeBroken(serverLevel, player);
			}
		});

		// Угли и страницы дневника в сундуках ванильных заброшенных лагерей.
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (source.isBuiltin() && key.identifier().getPath().startsWith("chests/abandoned_camp")) {
				tableBuilder.withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.EMBER)));
				tableBuilder.withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.DIARY_PAGE)));
			}
		});
	}
}
