package com.grim3212.assorted.seacreatures.common.entity;

import com.grim3212.assorted.seacreatures.api.SeaCreaturesTags;
import com.grim3212.assorted.seacreatures.common.entity.ai.GrazeGoal;
import com.grim3212.assorted.seacreatures.common.entity.ai.RollGoal;
import com.grim3212.assorted.seacreatures.common.loot.SeaCreaturesLootTables;
import com.grim3212.assorted.seacreatures.common.sounds.SeaCreaturesSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.TryFindLiquidGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The sea cow: grazes the seagrass of swamps and warm coasts, snorts at the surface every few minutes, is a dugong
 * in the warm ocean, and grows a coat of algae a brush takes off. An Animal, not a WaterAnimal, so it breeds and keeps as the seal does.
 */
public class Manatee extends Animal {

    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Manatee.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GRAZING = SynchedEntityData.defineId(Manatee.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOSS = SynchedEntityData.defineId(Manatee.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROLL = SynchedEntityData.defineId(Manatee.class, EntityDataSerializers.INT);
    /** A dolphin's four minutes between breaths. */
    private static final int AIR = 4800;
    /** Only a breath after at least this long under is worth a snort: skimming the surface it just breathes. */
    private static final int BREATH_HELD = 400;
    /** Two minutes out of the water before it starts to dry out, as a dolphin does. */
    private static final int MOISTNESS = 2400;
    /** Ten minutes to half an hour in the water for a grown one's coat to thicken by one step. */
    private static final UniformInt MOSS_GROWS_IN = UniformInt.of(12000, 36000);
    /** How far a calf's call carries to a grown one, and how long that one takes to answer. */
    private static final double CALL_CARRIES = 8.0D;
    private static final UniformInt ANSWER_AFTER = UniformInt.of(10, 25);
    private static final int BRUSH_WEAR = 16;
    /** How deep under the surface one may spawn: they keep to shallow water, and a swamp has little else. */
    private static final int SPAWN_DEPTH = 8;
    private static final float GRAZE_EASE = 0.05F;
    /** Degrees a tick it turns at which it is leaning right over. */
    private static final float FULL_BANK_TURN = 6.0F;
    private static final float MAX_BANK = 0.3F;

    /** Made in registerGoals, which the constructor above this one calls before any field here is set. */
    private GrazeGoal grazeGoal;
    private RollGoal rollGoal;
    private int moistness = MOISTNESS;
    private int mossGrowth = MOSS_GROWS_IN.maxInclusive();
    private int answerIn;
    private int airO = AIR;

    // Client only, for the model: its pitch and the lean into a turn, both eased, 0 swimming to 1 nose down in the grass, and how far into a roll it is.
    private float swimPitch;
    private float swimPitchO;
    private float bank;
    private float bankO;
    private float grazeAmount;
    private float grazeAmountO;
    private int rollTicks;

    public Manatee(EntityType<? extends Manatee> type, Level level) {
        super(type, level);
        // No buoyancy from the control: nothing in travelInWater sinks it for that to hold up.
        this.moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, 0.02F, 0.08F, false);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.7D);
    }

    /** Near the top of the water, where the seagrass is; which biomes is the spawn habit's business. */
    public static boolean checkManateeSpawnRules(EntityType<Manatee> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        return pos.getY() >= level.getSeaLevel() - SPAWN_DEPTH && pos.getY() <= level.getSeaLevel();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, ManateeVariant.MANATEE.id());
        builder.define(GRAZING, false);
        builder.define(MOSS, ManateeMoss.NONE.id());
        builder.define(ROLL, ManateeRoll.NONE.id());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new BreathAirGoal(this));
        this.goalSelector.addGoal(0, new TryFindLiquidGoal(this, FluidTags.WATER));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.3D, swimmer -> DamageTypeTags.PANIC_CAUSES));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1D, this::isFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
        this.grazeGoal = new GrazeGoal(this);
        this.goalSelector.addGoal(5, this.grazeGoal);
        this.rollGoal = new RollGoal(this);
        this.goalSelector.addGoal(6, this.rollGoal);
        this.goalSelector.addGoal(7, new RandomSwimmingGoal(this, 1.0D, 10));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    /** Water over land, as the turtle has it: an animal's own liking for grass underfoot means nothing here. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).is(FluidTags.WATER) ? 10.0F : 0.0F;
    }

    @Override
    public int getMaxAirSupply() {
        return AIR;
    }

    /** One breath at the surface fills it, as a dolphin's does. */
    @Override
    protected int increaseAirSupply(int currentSupply) {
        return this.getMaxAirSupply();
    }

    public ManateeVariant getVariant() {
        return ManateeVariant.byId(this.entityData.get(VARIANT));
    }

    public void setVariant(ManateeVariant variant) {
        this.entityData.set(VARIANT, variant.id());
    }

    public ManateeMoss getMoss() {
        return ManateeMoss.byId(this.entityData.get(MOSS));
    }

    public void setMoss(ManateeMoss moss) {
        this.entityData.set(MOSS, moss.id());
    }

    /** Ticks until a grown one in the water grows its next coat; set short to hurry it. */
    public void setMossGrowth(int ticks) {
        this.mossGrowth = ticks;
    }

    private void resetMossGrowth() {
        this.mossGrowth = MOSS_GROWS_IN.sample(this.random);
    }

    public ManateeRoll getRoll() {
        return ManateeRoll.byId(this.entityData.get(ROLL));
    }

    public void setRoll(ManateeRoll roll) {
        this.entityData.set(ROLL, roll.id());
    }

    public boolean isRolling() {
        return this.getRoll() != ManateeRoll.NONE;
    }

    public boolean isGrazing() {
        return this.entityData.get(GRAZING);
    }

    public void setGrazing(boolean grazing) {
        this.entityData.set(GRAZING, grazing);
    }

    /** Has it look for seagrass the next chance it gets, not whenever it next feels like it. */
    public void graze() {
        this.grazeGoal.trigger();
    }

    /** Has it roll over the next chance it gets, given company. */
    public void play() {
        this.rollGoal.trigger();
    }

    /** Ticks left before it starts to dry out; full while it is in the water or the rain. */
    public void setMoistness(int moistness) {
        this.moistness = moistness;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData) {
        this.setAirSupply(this.getMaxAirSupply());
        this.setVariant(ManateeVariant.forBiome(level.getBiome(this.blockPosition())));
        // Algae comes with age: a calf is born clean and stays so, only a grown one spawns with a coat.
        if (!this.isBaby()) {
            this.setMoss(ManateeMoss.random(this.random));
        }
        this.resetMossGrowth();
        return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SeaCreaturesTags.Items.MANATEE_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BRUSH) && this.brushOffMoss(player, stack)) {
            stack.hurtAndBreak(BRUSH_WEAR, player, hand.asEquipmentSlot());
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /** One coat off a grown mossy one, dropping what the table for that much algae says; a clean one or a calf has nothing to brush. */
    public boolean brushOffMoss(@Nullable Entity brusher, ItemStack brush) {
        ManateeMoss moss = this.getMoss();
        if (this.isBaby() || moss == ManateeMoss.NONE) {
            return false;
        }
        if (this.level() instanceof ServerLevel level) {
            this.dropFromEntityInteractLootTable(level, moss == ManateeMoss.HEAVY ? SeaCreaturesLootTables.MANATEE_BRUSH_HEAVY : SeaCreaturesLootTables.MANATEE_BRUSH_LIGHT, brusher, brush, this::spawnAtLocation);
            this.setMoss(moss.thinner());
            this.resetMossGrowth();
            this.playSound(SoundEvents.ARMADILLO_BRUSH);
            this.gameEvent(GameEvent.ENTITY_INTERACT);
        }
        return true;
    }

    /** A calf takes after one parent or the other, as a cow's does. */
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Manatee calf = SeaCreaturesEntities.MANATEE.get().create(level, EntitySpawnReason.BREEDING);
        if (calf != null) {
            calf.setVariant(this.random.nextBoolean() || !(partner instanceof Manatee other) ? this.getVariant() : other.getVariant());
        }
        return calf;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SeaCreaturesSounds.MANATEE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SeaCreaturesSounds.MANATEE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SeaCreaturesSounds.MANATEE_HURT.get();
    }

    /** A calf has more to say than a grown one. */
    @Override
    public int getAmbientSoundInterval() {
        return this.isBaby() ? 40 : 80;
    }

    /** A calf's squeak gets an answer from the nearest grown one within earshot, a moment later. */
    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (this.isBaby() && this.level() instanceof ServerLevel level) {
            level.getEntitiesOfClass(Manatee.class, this.getBoundingBox().inflate(CALL_CARRIES), other -> !other.isBaby() && other.isAlive())
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr))
                    .ifPresent(other -> other.answerIn = ANSWER_AFTER.sample(this.random));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isNoAi()) {
            this.setAirSupply(this.getMaxAirSupply());
        }
        if (this.level().isClientSide()) {
            this.swimPitchO = this.swimPitch;
            this.bankO = this.bank;
            this.grazeAmountO = this.grazeAmount;
            this.swimPitch += (this.getXRot() - this.swimPitch) * 0.2F;
            float turn = Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO);
            this.bank += (Mth.clamp(turn / FULL_BANK_TURN, -1.0F, 1.0F) * MAX_BANK - this.bank) * 0.15F;
            this.grazeAmount = Mth.clamp(this.grazeAmount + (this.isGrazing() ? GRAZE_EASE : -GRAZE_EASE), 0.0F, 1.0F);
            this.rollTicks = this.isRolling() ? this.rollTicks + 1 : 0;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
            return;
        }
        if (this.isInWaterOrRain()) {
            this.moistness = MOISTNESS;
        } else if (--this.moistness <= 0) {
            this.hurtServer(level, this.damageSources().dryOut(), 1.0F);
        }
        if (!this.isBaby() && this.isInWater() && this.getMoss() != ManateeMoss.HEAVY && --this.mossGrowth <= 0) {
            this.setMoss(this.getMoss().thicker());
            this.resetMossGrowth();
        }
        if (this.answerIn > 0 && --this.answerIn == 0) {
            this.playAmbientSound();
            this.ambientSoundTime = -this.getAmbientSoundInterval();
        }
        // A full breath after a long time under is the surfacing: the one tick the supply jumps from low to full.
        if (this.getAirSupply() >= this.getMaxAirSupply() && this.airO <= this.getMaxAirSupply() - BREATH_HELD) {
            this.snort(level);
        }
        this.airO = this.getAirSupply();
    }

    /** The snort and the spray of a breath let out at the surface, from about where the nostrils are. */
    private void snort(ServerLevel level) {
        this.playSound(SeaCreaturesSounds.MANATEE_BREATHE.get(), 0.8F, this.getVoicePitch());
        Vec3 nose = this.position().add(Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(0.9D * this.getAgeScale())).add(0.0D, this.getBbHeight() * 0.9D, 0.0D);
        level.sendParticles(ParticleTypes.SPLASH, nose.x, nose.y, nose.z, 12, 0.2D, 0.05D, 0.2D, 0.15D);
    }

    /** Its pitch in degrees, eased so a dive is a curve and not a snap. Client only. */
    public float getSwimPitch(float partialTick) {
        return Mth.lerp(partialTick, this.swimPitchO, this.swimPitch);
    }

    /** How far it leans into the turn it is making, in radians. Client only. */
    public float getBank(float partialTick) {
        return Mth.lerp(partialTick, this.bankO, this.bank);
    }

    /** 0 swimming to 1 nose down in the seagrass. Client only. */
    public float getGrazeAmount(float partialTick) {
        return Mth.lerp(partialTick, this.grazeAmountO, this.grazeAmount);
    }

    /** How far round its roll has got, in radians, eased in and out so it starts and finishes gently. Client only. */
    public float getRollAngle(float partialTick) {
        ManateeRoll roll = this.getRoll();
        if (roll == ManateeRoll.NONE) {
            return 0.0F;
        }
        float progress = Mth.clamp((this.rollTicks + partialTick) / roll.duration(), 0.0F, 1.0F);
        return Mth.TWO_PI * progress * progress * (3.0F - 2.0F * progress);
    }

    @Override
    protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
        this.moveRelative(this.getSpeed(), input);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("Variant", ManateeVariant.CODEC, this.getVariant());
        output.store("Moss", ManateeMoss.CODEC, this.getMoss());
        output.putInt("MossGrowth", this.mossGrowth);
        output.putInt("Moistness", this.moistness);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVariant(input.read("Variant", ManateeVariant.CODEC).orElse(ManateeVariant.MANATEE));
        this.setMoss(input.read("Moss", ManateeMoss.CODEC).orElse(ManateeMoss.NONE));
        this.mossGrowth = input.getIntOr("MossGrowth", MOSS_GROWS_IN.maxInclusive());
        this.moistness = input.getIntOr("Moistness", MOISTNESS);
    }
}
