package ru.lesforest.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ловушка: срабатывает, когда на неё наступает Корневик (проверка в самой сущности). */
public class SnareBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2, 15);

	public SnareBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
