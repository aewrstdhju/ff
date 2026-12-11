package ru.lesforest.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import ru.lesforest.LesForest;

/** Всё сохраняемое состояние приключения (одно на мир). */
public class ForestState extends SavedData {
	public boolean active;
	public BlockPos camp = BlockPos.ZERO;
	public BlockPos heart = BlockPos.ZERO;
	public int day = 1;
	public int radius = Balance.START_RADIUS;
	public int fuel;
	public int pages;
	public int anger;
	public int cycle;
	public int pendingTrees;
	public int brokenToday;
	public boolean heartBurned;
	public boolean won;
	public boolean slainTonight;
	public boolean mealToday;
	public String bossId = "";

	/** Codec вмещает не больше 16 полей, поэтому прогресс вынесен в отдельные группы. */
	private record Place(boolean active, BlockPos camp, BlockPos heart) {
		static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.fieldOf("active").forGetter(Place::active),
				BlockPos.CODEC.fieldOf("camp").forGetter(Place::camp),
				BlockPos.CODEC.fieldOf("heart").forGetter(Place::heart)
		).apply(i, Place::new));
	}

	private record Numbers(int day, int radius, int fuel, int pages, int anger, int cycle, int pendingTrees, int brokenToday) {
		static final Codec<Numbers> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("day").forGetter(Numbers::day),
				Codec.INT.fieldOf("radius").forGetter(Numbers::radius),
				Codec.INT.fieldOf("fuel").forGetter(Numbers::fuel),
				Codec.INT.fieldOf("pages").forGetter(Numbers::pages),
				Codec.INT.fieldOf("anger").forGetter(Numbers::anger),
				Codec.INT.fieldOf("cycle").forGetter(Numbers::cycle),
				Codec.INT.fieldOf("pending_trees").forGetter(Numbers::pendingTrees),
				Codec.INT.fieldOf("broken_today").forGetter(Numbers::brokenToday)
		).apply(i, Numbers::new));
	}

	private record Flags(boolean heartBurned, boolean won, boolean slainTonight, boolean mealToday, String bossId) {
		static final Codec<Flags> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.fieldOf("heart_burned").forGetter(Flags::heartBurned),
				Codec.BOOL.fieldOf("won").forGetter(Flags::won),
				Codec.BOOL.fieldOf("slain_tonight").forGetter(Flags::slainTonight),
				Codec.BOOL.fieldOf("meal_today").forGetter(Flags::mealToday),
				Codec.STRING.fieldOf("boss_id").forGetter(Flags::bossId)
		).apply(i, Flags::new));
	}

	private static final Codec<ForestState> CODEC = RecordCodecBuilder.create(i -> i.group(
			Place.CODEC.fieldOf("place").forGetter((ForestState s) -> new Place(s.active, s.camp, s.heart)),
			Numbers.CODEC.fieldOf("numbers").forGetter((ForestState s) -> new Numbers(
					s.day, s.radius, s.fuel, s.pages, s.anger, s.cycle, s.pendingTrees, s.brokenToday)),
			Flags.CODEC.fieldOf("flags").forGetter((ForestState s) -> new Flags(
					s.heartBurned, s.won, s.slainTonight, s.mealToday, s.bossId))
	).apply(i, ForestState::load));

	private static final SavedDataType<ForestState> TYPE =
			new SavedDataType<>(LesForest.id("forest"), ForestState::new, CODEC, null);

	private static ForestState load(Place p, Numbers n, Flags f) {
		ForestState s = new ForestState();
		s.active = p.active();
		s.camp = p.camp();
		s.heart = p.heart();
		s.day = n.day();
		s.radius = n.radius();
		s.fuel = n.fuel();
		s.pages = n.pages();
		s.anger = n.anger();
		s.cycle = n.cycle();
		s.pendingTrees = n.pendingTrees();
		s.brokenToday = n.brokenToday();
		s.heartBurned = f.heartBurned();
		s.won = f.won();
		s.slainTonight = f.slainTonight();
		s.mealToday = f.mealToday();
		s.bossId = f.bossId();
		return s;
	}

	public static ForestState get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}
}
