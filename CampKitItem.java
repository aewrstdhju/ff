package ru.lesforest.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import ru.lesforest.block.ModBlocks;

/** Рюкзак: ставит палатку; приседая, нажми по палатке, чтобы свернуть. */
public class CampKitItem extends Item {
	public CampKitItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();

		if (player == null) {
			return InteractionResult.PASS;
		}

		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		BlockPos clicked = context.getClickedPos();

		if (player.isShiftKeyDown() && level.getBlockState(clicked).is(ModBlocks.TENT_CANVAS)) {
			for (BlockPos pos : BlockPos.betweenClosed(clicked.offset(-4, -3, -4), clicked.offset(4, 3, 4))) {
				if (level.getBlockState(pos).is(ModBlocks.TENT_CANVAS)) {
					level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}

			return InteractionResult.SUCCESS;
		}

		// Двускатная палатка 3x3 перед игроком, вход со стороны игрока.
		Direction forward = context.getHorizontalDirection();
		Direction right = forward.getClockWise();
		BlockPos base = clicked.relative(context.getClickedFace());
		List<BlockPos> canvas = new ArrayList<>();

		for (int depth = 0; depth < 3; depth++) {
			BlockPos row = base.relative(forward, depth);
			canvas.add(row.relative(right, -1));
			canvas.add(row.relative(right, 1));
			canvas.add(row.above(2));
			canvas.add(row.above().relative(right, -1));
			canvas.add(row.above().relative(right, 1));
		}

		canvas.add(base.relative(forward, 2));
		canvas.add(base.relative(forward, 2).above());

		for (BlockPos pos : canvas) {
			if (!level.getBlockState(pos).canBeReplaced()) {
				player.sendOverlayMessage(Component.translatable("message.lesforest.no_space"));
				return InteractionResult.SUCCESS;
			}
		}

		for (BlockPos pos : canvas) {
			level.setBlockAndUpdate(pos, ModBlocks.TENT_CANVAS.defaultBlockState());
		}

		return InteractionResult.SUCCESS;
	}
}
