package ru.lesforest.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import ru.lesforest.entity.RootmanEntity;

public class EchoLanternItem extends Item {
	public EchoLanternItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel) {
			AABB area = new AABB(player.blockPosition()).inflate(12.0);

			for (RootmanEntity rootman : serverLevel.getEntitiesOfClass(RootmanEntity.class, area)) {
				rootman.stun(100);
				player.sendOverlayMessage(Component.translatable("message.lesforest.stunned"));
			}

			serverLevel.playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
			player.getCooldowns().addCooldown(player.getItemInHand(hand), 20 * 30);
		}

		return InteractionResult.SUCCESS;
	}
}
