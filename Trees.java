package ru.lesforest.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Простые тополя из блоков 26.3 (ищутся по ID, запасной вариант: берёза). */
final class Trees {
	private static final String[] LEAVES = {"red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves"};

	private Trees() {
	}

	private static Block block(String name, Block fallback) {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(name)).orElse(fallback);
	}

	static void plant(ServerLevel level, BlockPos base) {
		BlockState log = block("poplar_log", Blocks.BIRCH_LOG).defaultBlockState();
		BlockState leaves = block(LEAVES[level.getRandom().nextInt(LEAVES.length)], Blocks.BIRCH_LEAVES).defaultBlockState();

		if (leaves.hasProperty(LeavesBlock.PERSISTENT)) {
			leaves = leaves.setValue(LeavesBlock.PERSISTENT, true);
		}

		int height = 6 + level.getRandom().nextInt(3);

		// Не растить сквозь постройки.
		for (int y = 0; y <= height + 1; y++) {
			if (!level.getBlockState(base.above(y)).canBeReplaced()) {
				return;
			}
		}

		for (int y = 2; y <= height + 1; y++) {
			int r = y > height - 1 ? 0 : 1;

			for (int x = -r; x <= r; x++) {
				for (int z = -r; z <= r; z++) {
					BlockPos pos = base.offset(x, y, z);

					if (level.getBlockState(pos).isAir()) {
						level.setBlockAndUpdate(pos, leaves);
					}
				}
			}
		}

		for (int y = 0; y < height; y++) {
			level.setBlockAndUpdate(base.above(y), log);
		}

		level.setBlockAndUpdate(base.below(), Blocks.PODZOL.defaultBlockState());
	}
}
