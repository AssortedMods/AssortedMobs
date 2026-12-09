package com.grim3212.assorted.seacreatures.common.entity.ai;

import com.grim3212.assorted.seacreatures.api.SeaCreaturesTags;
import com.grim3212.assorted.seacreatures.common.entity.Manatee;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;

/**
 * Now and then a manatee swims to a seagrass bed nearby and grazes it for a while; the seagrass is none
 * the worse for it. The nosing down is the model's; this gets it there and holds it still.
 */
public class GrazeGoal extends Goal {

    /** One go in this many ticks, on average. */
    private static final int INTERVAL = 400;
    private static final int RANGE = 10;
    private static final int VERTICAL_RANGE = 4;
    private static final double ARRIVED_WITHIN = 1.75D;
    private static final int GIVE_UP_TICKS = 300;
    private static final int MIN_GRAZE_TICKS = 80;
    private static final int MAX_GRAZE_TICKS = 200;
    private static final int MOUTHFUL_EVERY = 30;
    private static final int REMEMBERED_FAILURES = 8;

    private final Manatee manatee;
    private final Deque<BlockPos> gaveUpOn = new ArrayDeque<>();
    private boolean forceTrigger;
    private BlockPos target;
    private int ticks;
    private int grazeTicks;
    private boolean arrived;

    public GrazeGoal(Manatee manatee) {
        this.manatee = manatee;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public void trigger() {
        this.forceTrigger = true;
    }

    @Override
    public boolean canUse() {
        if (!this.manatee.isInWater() || (!this.forceTrigger && this.manatee.getRandom().nextInt(reducedTickDelay(INTERVAL)) != 0)) {
            return false;
        }

        this.forceTrigger = false;
        return this.findBed();
    }

    /** The nearest seagrass with water over it to hang in, skipping any it has already failed to reach. withinManhattan walks outward. */
    private boolean findBed() {
        BlockPos at = this.manatee.blockPosition();
        for (BlockPos pos : BlockPos.withinManhattan(at, RANGE)) {
            if (Math.abs(pos.getY() - at.getY()) <= VERTICAL_RANGE && this.isSeagrass(pos) && this.manatee.level().getFluidState(pos.above()).is(FluidTags.WATER) && !this.gaveUpOn.contains(pos)) {
                this.target = pos.immutable();
                return true;
            }
        }
        return false;
    }

    private boolean isSeagrass(BlockPos pos) {
        return this.manatee.level().getBlockState(pos).is(SeaCreaturesTags.Blocks.MANATEE_GRAZES);
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.grazeTicks = 0;
        this.arrived = false;
        this.swimToTarget();
    }

    private void swimToTarget() {
        this.manatee.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY() + 1.0D, this.target.getZ() + 0.5D, 1.0D);
    }

    @Override
    public boolean canContinueToUse() {
        // A fright ends it without being asked: the panic goal outranks this one.
        return this.manatee.isInWater() && this.isSeagrass(this.target) && (this.arrived ? this.grazeTicks > 0 : this.ticks < GIVE_UP_TICKS);
    }

    @Override
    public void stop() {
        this.manatee.setGrazing(false);
        this.manatee.getNavigation().stop();
        if (!this.arrived) {
            this.gaveUpOn.addLast(this.target);
            if (this.gaveUpOn.size() > REMEMBERED_FAILURES) {
                this.gaveUpOn.removeFirst();
            }
        } else if (this.manatee.isBaby()) {
            // A calf grows on it, as a lamb does on grass.
            this.manatee.ageUp(60);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.ticks++;
        Vec3 bed = Vec3.atCenterOf(this.target);
        if (this.arrived) {
            this.grazeTicks--;
            this.manatee.getLookControl().setLookAt(bed);
            // Held over the bed: nothing sinks it, but what it arrived with would carry it on past.
            this.manatee.setDeltaMovement(this.manatee.getDeltaMovement().scale(0.7D));
            if (this.grazeTicks % MOUTHFUL_EVERY == 0) {
                this.mouthful(bed);
            }
        } else if (this.target.closerToCenterThan(this.manatee.position(), ARRIVED_WITHIN)) {
            this.manatee.getNavigation().stop();
            this.manatee.setGrazing(true);
            this.arrived = true;
            this.grazeTicks = MIN_GRAZE_TICKS + this.manatee.getRandom().nextInt(MAX_GRAZE_TICKS - MIN_GRAZE_TICKS);
        } else if (this.manatee.getNavigation().isDone()) {
            this.swimToTarget();
        }
    }

    /** A soft munch and a few bits of seagrass let go into the water. */
    private void mouthful(Vec3 bed) {
        Level level = this.manatee.level();
        this.manatee.playSound(SoundEvents.GENERIC_EAT.value(), 0.4F, 0.5F + this.manatee.getRandom().nextFloat() * 0.2F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(this.target)), bed.x, bed.y + 0.5D, bed.z, 6, 0.25D, 0.1D, 0.25D, 0.0D);
        }
    }
}
