package ru.lesforest.world;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import ru.lesforest.block.CampHeartBlock;
import ru.lesforest.block.ModBlocks;
import ru.lesforest.entity.ModEntities;
import ru.lesforest.entity.RootmanEntity;

public final class ForestManager {
	private static boolean wasDark;

	private ForestManager() {
	}

	public static void tick(ServerLevel level) {
		ForestState s = ForestState.get(level.getServer());
		boolean dark = level.isThundering() ? wasDark : level.isDarkOutside();
		boolean dawn = wasDark && !dark;
		wasDark = dark;

		if (!s.active || s.won) {
			return;
		}

		if (dawn) {
			newDay(level, s);
		}

		long time = level.getGameTime();

		if (dark) {
			burnFuel(level, s);

			if (time % 10 == 0) {
				echoes(level, s);
			}
		}

		if (s.pendingTrees > 0 && time % 5 == 0) {
			growOne(level, s);
		}

		if (time % 100 == 0 && (s.heartBurned || (dark && !s.slainTonight))) {
			ensureRootman(level, s);
		}
	}

	public static void newDay(ServerLevel level, ForestState s) {
		int growth = Math.max(1, Balance.GROWTH_PER_DAY - s.brokenToday);
		int before = Balance.stage(s.radius);

		s.day++;
		s.slainTonight = false;
		s.mealToday = false;
		s.brokenToday = 0;

		if (!s.heartBurned) {
			s.radius = Math.min(Balance.MAX_RADIUS, s.radius + growth);
			s.pendingTrees += growth * Balance.TREES_PER_BLOCK_OF_GROWTH;
			placeRootNode(level, s);
		}

		s.setDirty();
		broadcast(level, Component.translatable("message.lesforest.new_day", s.day, s.radius));

		if (Balance.stage(s.radius) > before) {
			broadcast(level, Component.translatable("message.lesforest.stage." + Balance.stage(s.radius)));
		}
	}

	private static void burnFuel(ServerLevel level, ForestState s) {
		if (s.fuel <= 0) {
			return;
		}

		s.fuel--;
		s.setDirty();

		if (s.fuel == 1200) {
			broadcast(level, Component.translatable("message.lesforest.fuel_low"));
		}

		if (s.fuel == 0) {
			setLit(level, s, false);
			broadcast(level, Component.translatable("message.lesforest.fire_out"));
		}
	}

	public static void setLit(ServerLevel level, ForestState s, boolean lit) {
		if (!level.isLoaded(s.camp)) {
			return;
		}

		BlockState state = level.getBlockState(s.camp);

		if (state.is(ModBlocks.CAMP_HEART)) {
			level.setBlockAndUpdate(s.camp, state.setValue(CampHeartBlock.LIT, lit));
		}
	}

	public static int campTier(ServerLevel level, ForestState s) {
		BlockState state = level.getBlockState(s.camp);
		return state.is(ModBlocks.CAMP_HEART) ? state.getValue(CampHeartBlock.TIER) : 0;
	}

	/** Радиус света костра; 0, если костёр погас или сломан. */
	public static int safeRadius(ServerLevel level, ForestState s) {
		if (!s.active || s.fuel <= 0 || !level.isLoaded(s.camp)) {
			return 0;
		}

		int tier = campTier(level, s);
		return tier == 0 ? 0 : Balance.SAFE_RADIUS[tier - 1];
	}

	/** Эхо путников: призрачный след вокруг лагеря. */
	private static void echoes(ServerLevel level, ForestState s) {
		double angle = (level.getGameTime() % 1200) / 1200.0 * Math.PI * 2;
		double x = s.camp.getX() + 0.5 + Math.cos(angle) * 6;
		double z = s.camp.getZ() + 0.5 + Math.sin(angle) * 6;
		level.sendParticles(ParticleTypes.SOUL, x, s.camp.getY() + 1.0, z, 3, 0.1, 0.4, 0.1, 0.01);
	}

	private static BlockPos surface(ServerLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	private static BlockPos randomInRing(RandomSource random, BlockPos center, int min, int max) {
		double angle = random.nextDouble() * Math.PI * 2;
		double distance = min + random.nextDouble() * Math.max(1, max - min);
		return center.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
	}

	private static boolean isSoil(BlockState state) {
		return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.COARSE_DIRT);
	}

	/** Одна попытка вырастить тополь: только в загруженных чанках, на земле и вдали от лагеря. */
	private static void growOne(ServerLevel level, ForestState s) {
		s.pendingTrees--;
		s.setDirty();

		BlockPos column = randomInRing(level.getRandom(), s.heart, 4, s.radius);

		if (!level.isLoaded(column) || column.distSqr(s.camp.atY(column.getY())) < 26 * 26) {
			return;
		}

		BlockPos base = surface(level, column.getX(), column.getZ());

		if (isSoil(level.getBlockState(base.below())) && level.getBlockState(base).canBeReplaced()) {
			Trees.plant(level, base);
		}
	}

	private static void placeRootNode(ServerLevel level, ForestState s) {
		for (int attempt = 0; attempt < 10; attempt++) {
			BlockPos column = randomInRing(level.getRandom(), s.heart, 6, Math.min(s.radius, 48));

			if (!level.isLoaded(column)) {
				continue;
			}

			BlockPos pos = surface(level, column.getX(), column.getZ());

			if (isSoil(level.getBlockState(pos.below())) && level.getBlockState(pos).canBeReplaced()) {
				level.setBlockAndUpdate(pos, ModBlocks.ROOT_NODE.defaultBlockState());
				return;
			}
		}
	}

	public static void start(ServerLevel level, BlockPos camp, ServerPlayer player) {
		ForestState s = ForestState.get(level.getServer());
		BlockPos column = randomInRing(level.getRandom(), camp, Balance.HEART_DISTANCE, Balance.HEART_DISTANCE);
		level.getChunk(column.getX() >> 4, column.getZ() >> 4);

		s.active = true;
		s.won = false;
		s.heartBurned = false;
		s.slainTonight = false;
		s.mealToday = false;
		s.camp = camp.immutable();
		s.heart = surface(level, column.getX(), column.getZ());
		s.day = 1;
		s.radius = Balance.START_RADIUS;
		s.fuel = Balance.START_FUEL;
		s.pages = 0;
		s.anger = 0;
		s.brokenToday = 0;
		s.pendingTrees = 60;
		s.bossId = "";
		s.setDirty();

		level.setBlockAndUpdate(s.heart, ModBlocks.FOREST_HEART.defaultBlockState());

		for (int i = 0; i < 3; i++) {
			placeRootNode(level, s);
		}

		level.setBlockAndUpdate(s.camp, ModBlocks.CAMP_HEART.defaultBlockState().setValue(CampHeartBlock.LIT, true));
		broadcast(level, Component.translatable("message.lesforest.start"));
	}

	public static void onRootNodeBroken(ServerLevel level, Player player) {
		ForestState s = ForestState.get(level.getServer());

		if (s.active && !s.won) {
			s.anger = Math.min(10, s.anger + 1);
			s.brokenToday++;
			s.setDirty();
			player.sendOverlayMessage(Component.translatable("message.lesforest.node_broken"));
		}
	}

	private static void ensureRootman(ServerLevel level, ForestState s) {
		if (!s.bossId.isEmpty()) {
			Entity current = level.getEntity(UUID.fromString(s.bossId));

			if (current != null && current.isAlive()) {
				return;
			}
		}

		boolean someoneInForest = level.players().stream().anyMatch(p -> !p.isSpectator()
				&& p.blockPosition().atY(s.heart.getY()).distSqr(s.heart) < (double) (s.radius + 48) * (s.radius + 48));

		if (!someoneInForest) {
			return;
		}

		for (int attempt = 0; attempt < 12; attempt++) {
			BlockPos column = randomInRing(level.getRandom(), s.heart, 4, s.radius);

			if (!level.isLoaded(column) || column.distSqr(s.camp.atY(column.getY())) < 32 * 32) {
				continue;
			}

			if (spawnRootman(level, s, surface(level, column.getX(), column.getZ()))) {
				return;
			}
		}
	}

	private static boolean spawnRootman(ServerLevel level, ForestState s, BlockPos pos) {
		RootmanEntity rootman = ModEntities.ROOTMAN.spawn(level, pos, EntitySpawnReason.EVENT);

		if (rootman == null) {
			return false;
		}

		rootman.configure(Balance.stage(s.radius), s.anger, s.cycle, s.heartBurned);
		s.bossId = rootman.getUUID().toString();
		s.setDirty();
		level.playSound(null, pos, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.4F);
		return true;
	}

	public static void burnHeart(ServerLevel level, BlockPos pos, ServerPlayer player) {
		ForestState s = ForestState.get(level.getServer());

		if (!s.active || !pos.equals(s.heart)) {
			return;
		}

		if (s.pages < Balance.PAGES_TO_BURN_HEART || campTier(level, s) < 4) {
			player.sendSystemMessage(Component.translatable("message.lesforest.heart_resists",
					s.pages, Balance.PAGES_TO_BURN_HEART));
			return;
		}

		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 200, 1.5, 1.5, 1.5, 0.05);

		// Убрать обычного Корневика, чтобы вышел финальный.
		if (!s.bossId.isEmpty()) {
			Entity current = level.getEntity(UUID.fromString(s.bossId));

			if (current != null) {
				current.discard();
			}
		}

		s.heartBurned = true;
		s.pendingTrees = 0;
		s.bossId = "";
		s.setDirty();
		broadcast(level, Component.translatable("message.lesforest.heart_burned"));
		spawnRootman(level, s, pos);
	}

	public static void onRootmanDeath(ServerLevel level, RootmanEntity rootman) {
		ForestState s = ForestState.get(level.getServer());

		if (!rootman.getUUID().toString().equals(s.bossId)) {
			return;
		}

		s.bossId = "";
		s.slainTonight = true;

		if (s.heartBurned) {
			s.won = true;
			broadcast(level, Component.translatable("message.lesforest.victory"));
		} else {
			broadcast(level, Component.translatable("message.lesforest.will_return"));
		}

		s.setDirty();
	}

	public static boolean readPage(ServerLevel level, ServerPlayer player) {
		ForestState s = ForestState.get(level.getServer());

		if (!s.active) {
			player.sendOverlayMessage(Component.translatable("message.lesforest.not_started"));
			return false;
		}

		if (s.pages >= Balance.PAGES_TOTAL) {
			player.sendOverlayMessage(Component.translatable("message.lesforest.all_pages"));
			return false;
		}

		s.pages++;
		s.setDirty();
		player.sendSystemMessage(Component.translatable("diary.lesforest." + s.pages));
		return true;
	}

	/** Вторая концовка: идти за экспедицией дальше, в более сильный лес. */
	public static boolean goDeeper(ServerLevel level, ServerPlayer player) {
		ForestState s = ForestState.get(level.getServer());

		if (!s.won) {
			player.sendOverlayMessage(Component.translatable("message.lesforest.not_yet"));
			return false;
		}

		s.cycle++;
		s.active = false;
		s.won = false;
		s.setDirty();
		broadcast(level, Component.translatable("message.lesforest.go_deeper", s.cycle));
		return true;
	}

	public static void broadcast(ServerLevel level, Component message) {
		for (ServerPlayer player : level.players()) {
			player.sendSystemMessage(message);
		}
	}
}
