package ru.lesforest.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import ru.lesforest.block.ModBlocks;
import ru.lesforest.item.ModItems;
import ru.lesforest.world.Balance;
import ru.lesforest.world.ForestManager;
import ru.lesforest.world.ForestState;

public class RootmanEntity extends Monster {
	private int stage = 1;
	private boolean finalForm;
	private int stunTicks;

	public RootmanEntity(EntityType<? extends RootmanEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createRootmanAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.ATTACK_DAMAGE, 4.0)
				.add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.FOLLOW_RANGE, 40.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
				.add(Attributes.STEP_HEIGHT, 1.0);
	}

	public void configure(int newStage, int anger, int cycle, boolean isFinal) {
		this.stage = newStage;
		this.finalForm = isFinal;
		int i = newStage - 1;
		double multiplier = 1.0 + 0.25 * cycle;
		double health = (Balance.HEALTH[i] + (isFinal ? 100 : 0)) * multiplier;

		getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((Balance.DAMAGE[i] + anger * 0.5) * multiplier);
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Balance.SPEED[i]);
		getAttribute(Attributes.SCALE).setBaseValue(Balance.SCALE[i]);
		setHealth((float) health);
		setPersistenceRequired();
	}

	public void stun(int ticks) {
		stunTicks = Math.max(stunTicks, ticks);
		getNavigation().stop();
		addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6));
		addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 4));
		addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks));
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void tick() {
		super.tick();

		if (!(level() instanceof ServerLevel serverLevel) || !isAlive()) {
			return;
		}

		ForestState s = ForestState.get(serverLevel.getServer());

		// Лишние или устаревшие копии исчезают. Призванные командой (bossId пуст) остаются.
		if (!s.bossId.isEmpty() && !s.bossId.equals(getUUID().toString()) && tickCount > 20) {
			discard();
			return;
		}

		// На рассвете уходит; на 4-й стадии остаётся возле сердца леса.
		if (!finalForm && !s.bossId.isEmpty() && !serverLevel.isDarkOutside()
				&& (stage < 4 || blockPosition().distSqr(s.heart) > 32 * 32)) {
			serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.4, 0.8, 0.4, 0.01);
			discard();
			return;
		}

		checkSnare(serverLevel);

		if (stunTicks > 0) {
			stunTicks--;
			getNavigation().stop();
			return;
		}

		if (!finalForm) {
			fearOfFire(serverLevel, s);
		}

		if (stage >= 2 && tickCount % 40 == 0) {
			snuffTorches(serverLevel);
		}

		if (stage >= 3) {
			roots(serverLevel);
			mimic(serverLevel);
		}
	}

	private void checkSnare(ServerLevel level) {
		BlockPos pos = blockPosition();

		if (level.getBlockState(pos).is(ModBlocks.SNARE)) {
			level.destroyBlock(pos, false);
			stun(finalForm ? 60 : 100);
		}
	}

	private void fearOfFire(ServerLevel level, ForestState s) {
		if (tickCount % 10 != 0) {
			return;
		}

		int safe = ForestManager.safeRadius(level, s);
		double distance = Math.sqrt(blockPosition().distSqr(s.camp));

		if (stage == 4) {
			// Сердце леса штурмует лагерь и душит огонь.
			if (safe > 0 && distance < safe + 8) {
				s.fuel = Math.max(1, s.fuel - 60);
				s.setDirty();
			}

			return;
		}

		if (safe > 0 && distance < safe + 2) {
			retreatFrom(s.camp);
		} else if (stage == 1 && level.getBrightness(LightLayer.BLOCK, blockPosition()) >= 8) {
			retreatFrom(blockPosition().relative(getDirection()));
		}
	}

	private void retreatFrom(BlockPos source) {
		double dx = getX() - source.getX();
		double dz = getZ() - source.getZ();
		double length = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
		setTarget(null);
		getNavigation().moveTo(getX() + dx / length * 12, getY(), getZ() + dz / length * 12, 1.3);
	}

	private void snuffTorches(ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-3, -1, -3), blockPosition().offset(3, 3, 3))) {
			BlockState state = level.getBlockState(pos);

			if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) {
				level.destroyBlock(pos, true);
			}
		}
	}

	private void roots(ServerLevel level) {
		LivingEntity target = getTarget();

		if (target != null && tickCount % 200 == 0 && distanceToSqr(target) < 16 * 16) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3));
			level.sendParticles(ParticleTypes.COMPOSTER, target.getX(), target.getY() + 0.2, target.getZ(), 40, 0.5, 0.2, 0.5, 0.0);
		}
	}

	private void mimic(ServerLevel level) {
		if (tickCount % 300 != 0) {
			return;
		}

		SoundEvent[] sounds = {SoundEvents.VILLAGER_AMBIENT, SoundEvents.PLAYER_HURT, SoundEvents.CREEPER_PRIMED};
		level.playSound(null, blockPosition(), sounds[random.nextInt(sounds.length)], SoundSource.HOSTILE, 2.0F, 0.9F);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean torch = source.getEntity() instanceof LivingEntity attacker
				&& attacker.getMainHandItem().is(ModItems.ETERNAL_TORCH);

		if (torch) {
			amount *= 1.5F;
			igniteForSeconds(4.0F);
		} else if (stunTicks == 0) {
			amount *= 0.5F; // Кора защищает от обычного оружия.
		}

		return super.hurtServer(level, source, amount);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);

		if (level() instanceof ServerLevel serverLevel) {
			spawnAtLocation(serverLevel, new ItemStack(ModItems.EMBER, stage));

			if (finalForm) {
				spawnAtLocation(serverLevel, new ItemStack(ModItems.EXPEDITION_TOKEN));
			} else {
				spawnAtLocation(serverLevel, new ItemStack(ModItems.DIARY_PAGE));
			}

			ForestManager.onRootmanDeath(serverLevel, this);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("stage", stage);
		output.putBoolean("final_form", finalForm);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		stage = Math.max(1, Math.min(4, input.getIntOr("stage", 1)));
		finalForm = input.getBooleanOr("final_form", false);
	}
}
