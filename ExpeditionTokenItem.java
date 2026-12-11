package ru.lesforest.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import ru.lesforest.world.ForestManager;

/** Нажатие по костру: вернуть экспедицию домой. Нажатие в воздух: идти дальше. */
public class ExpeditionTokenItem extends Item {
	public ExpeditionTokenItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
				&& ForestManager.goDeeper(serverLevel, serverPlayer)) {
			player.getItemInHand(hand).shrink(1);
		}

		return InteractionResult.SUCCESS;
	}
}
