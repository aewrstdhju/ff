package ru.lesforest.world;

/** Все числа баланса в одном месте. 20 тиков = 1 секунда. */
public final class Balance {
	public static final int START_RADIUS = 24;
	public static final int MAX_RADIUS = 128;
	public static final int GROWTH_PER_DAY = 4;
	public static final int TREES_PER_BLOCK_OF_GROWTH = 6;
	public static final int HEART_DISTANCE = 40;

	public static final int START_FUEL = 6000;
	public static final int MAX_FUEL = 24000;
	public static final int WOOD_FUEL = 1200;
	public static final int COAL_FUEL = 2400;

	public static final int[] SAFE_RADIUS = {8, 12, 16, 24};
	/** Угли для перехода 1→2, 2→3, 3→4. */
	public static final int[] UPGRADE_COST = {2, 3, 5};
	public static final int PAGES_TOTAL = 6;
	public static final int PAGES_TO_BURN_HEART = 3;

	// Корневик по стадиям 1..4
	public static final double[] HEALTH = {40, 70, 110, 160};
	public static final double[] DAMAGE = {4, 6, 8, 10};
	public static final double[] SPEED = {0.24, 0.28, 0.30, 0.32};
	public static final double[] SCALE = {1.0, 1.15, 1.3, 1.5};

	private Balance() {
	}

	/** Чем больше лес, тем выше стадия. */
	public static int stage(int radius) {
		if (radius >= 84) return 4;
		if (radius >= 64) return 3;
		if (radius >= 44) return 2;
		return 1;
	}
}
