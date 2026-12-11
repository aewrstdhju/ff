package ru.lesforest.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import ru.lesforest.block.CampHeartBlock;
import ru.lesforest.item.ModItems;

/** Что происходит при нажатии на костёр лагеря. */
public final class CampActions {
	private CampActions() {
	}

	public static void useEmpty(ServerLevel level, BlockPos pos, ServerPlayer player) {
		ForestState s = ForestState.get(level.getServer());

		if (!s.active) {
			ForestManager.start(level, pos, player);
		} else if (!pos.equals(s.camp)) {
			// Лагерь можно перенести, только если старый костёр сломан.
			if (level.isLoaded(s.camp) && ForestManager.campTier(level, s) > 0) {
				player.sendOverlayMessage(Component.translatable("message.lesforest.other_camp"));
			} else {
				s.camp = pos.immutable();
				s.setDirty();
				ForestManager.setLit(level, s, s.fuel > 0);
				player.sendOverlayMessage(Component.translatable("message.lesforest.camp_moved"));
			}
		} else {
			status(level, s, player);
		}
	}

	public static void status(ServerLevel level, ForestState s, ServerPlayer player) {
		if (!s.active) {
			player.sendSystemMessage(Component.translatable("message.lesforest.not_started"));
			return;
		}

		int tier = ForestManager.campTier(level, s);
		player.sendSystemMessage(Component.translatable("message.lesforest.status",
				s.day, s.radius, Balance.stage(s.radius), s.anger));
		player.sendSystemMessage(Component.translatable("message.lesforest.status_camp",
				tier, s.fuel / 20, s.pages, Balance.PAGES_TOTAL));

		if (tier >= 1 && tier < 4) {
			player.sendSystemMessage(Component.translatable("message.lesforest.next_upgrade", Balance.UPGRADE_COST[tier - 1]));
		}

		if (tier >= 3 && !s.heartBurned) {
			player.sendSystemMessage(Component.translatable("message.lesforest.signal", s.heart.getX(), s.heart.getZ()));
		}
	}

	public static void useItem(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack stack) {
		ForestState s = ForestState.get(level.getServer());

		if (!s.active || !pos.equals(s.camp)) {
			player.sendOverlayMessage(Component.translatable("message.lesforest.empty_hand_first"));
			return;
		}

		BlockState state = level.getBlockState(pos);
		int tier = state.getValue(CampHeartBlock.TIER);

		if (stack.is(ModItems.EXPEDITION_TOKEN)) {
			bringHome(level, s, player, stack);
		} else if (stack.is(ModItems.EMBER) && tier < 4) {
			upgrade(level, s, player, stack, state, tier);
		} else if (stack.is(Items.STICK) && tier == 4) {
			consume(player, stack, 1);
			give(player, new ItemStack(ModItems.ETERNAL_TORCH));
		} else if (stack.is(ModItems.CAMPFIRE_FUEL)) {
			addFuel(level, s, player, stack);
		} else if (stack.has(DataComponents.FOOD)) {
			meal(level, s, player, stack, tier);
		}
	}

	private static void addFuel(ServerLevel level, ForestState s, ServerPlayer player, ItemStack stack) {
		if (s.fuel >= Balance.MAX_FUEL) {
			return;
		}

		boolean coal = stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
		s.fuel = Math.min(Balance.MAX_FUEL, s.fuel + (coal ? Balance.COAL_FUEL : Balance.WOOD_FUEL));
		s.setDirty();
		consume(player, stack, 1);
		ForestManager.setLit(level, s, true);
		player.sendOverlayMessage(Component.translatable("message.lesforest.fuel", s.fuel / 20));
	}

	private static void upgrade(ServerLevel level, ForestState s, ServerPlayer player, ItemStack stack, BlockState state, int tier) {
		int cost = Balance.UPGRADE_COST[tier - 1];

		if (stack.getCount() < cost && !player.getAbilities().instabuild) {
			player.sendOverlayMessage(Component.translatable("message.lesforest.next_upgrade", cost));
			return;
		}

		consume(player, stack, cost);
		level.setBlockAndUpdate(s.camp, state.setValue(CampHeartBlock.TIER, tier + 1));
		level.playSound(null, s.camp, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 0.8F);
		ForestManager.broadcast(level, Component.translatable("message.lesforest.tier." + (tier + 1)));
	}

	/** Ужин у костра: сильнее, когда рядом компания; сидящие (например, на подушке) получают вдвое дольше. */
	private static void meal(ServerLevel level, ForestState s, ServerPlayer cook, ItemStack stack, int tier) {
		if (tier < 2 || s.fuel <= 0 || s.mealToday) {
			cook.sendOverlayMessage(Component.translatable("message.lesforest.no_meal"));
			return;
		}

		var company = level.players().stream().filter(p -> p.blockPosition().distSqr(s.camp) < 64).toList();
		int duration = 20 * 120 * Math.min(4, Math.max(1, company.size()));

		for (ServerPlayer player : company) {
			int time = player.isPassenger() ? duration * 2 : duration;
			player.addEffect(new MobEffectInstance(MobEffects.SPEED, time));
			player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, time));
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 15));
		}

		consume(cook, stack, 1);
		s.mealToday = true;
		s.setDirty();
	}

	/** Первая концовка: вернуть экспедицию домой. */
	private static void bringHome(ServerLevel level, ForestState s, ServerPlayer player, ItemStack stack) {
		if (!s.won) {
			return;
		}

		consume(player, stack, 1);
		give(player, new ItemStack(Items.TOTEM_OF_UNDYING));
		give(player, new ItemStack(Items.DIAMOND, 8 + 4 * s.cycle));
		s.active = false;
		s.won = false;
		s.cycle = 0;
		s.fuel = 0;
		s.setDirty();
		ForestManager.setLit(level, s, false);
		ForestManager.broadcast(level, Component.translatable("message.lesforest.home"));
	}

	private static void consume(ServerPlayer player, ItemStack stack, int count) {
		if (!player.getAbilities().instabuild) {
			stack.shrink(count);
		}
	}

	private static void give(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false);
		}
	}
}
