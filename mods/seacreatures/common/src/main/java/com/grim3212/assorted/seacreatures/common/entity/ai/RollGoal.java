package com.grim3212.assorted.seacreatures.common.entity.ai;

import com.grim3212.assorted.seacreatures.common.entity.Manatee;
import com.grim3212.assorted.seacreatures.common.entity.ManateeRoll;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Now and then, with another manatee for company, one rolls right over or turns a slow somersault, trailing
 * bubbles. The turning is the model's; this holds it still, drifting forward, for as long as the roll takes.
 */
public class RollGoal extends Goal {

    /** One go in this many ticks, on average, while it has company. */
    private static final int INTERVAL = 1200;
    private static final double COMPANY_WITHIN = 6.0D;
    private static final double DRIFT = 0.015D;

    private final Manatee manatee;
    private boolean forceTrigger;
    private int ticksLeft;

    public RollGoal(Manatee manatee) {
        this.manatee = manatee;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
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
        return this.hasCompany();
    }

    private boolean hasCompany() {
        return !this.manatee.level().getEntitiesOfClass(Manatee.class, this.manatee.getBoundingBox().inflate(COMPANY_WITHIN), other -> other != this.manatee && other.isAlive()).isEmpty();
    }

    @Override
    public void start() {
        ManateeRoll roll = ManateeRoll.random(this.manatee.getRandom());
        this.ticksLeft = roll.duration();
        this.manatee.setRoll(roll);
        this.manatee.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticksLeft > 0 && this.manatee.isInWater();
    }

    @Override
    public void stop() {
        this.manatee.setRoll(ManateeRoll.NONE);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.ticksLeft--;
        // A nudge along the way it faces, so it turns over on the move rather than on the spot.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.manatee.getYRot()).scale(DRIFT);
        this.manatee.setDeltaMovement(this.manatee.getDeltaMovement().scale(0.9D).add(ahead));
        if (this.manatee.level() instanceof ServerLevel level && this.ticksLeft % 2 == 0) {
            level.sendParticles(ParticleTypes.BUBBLE, this.manatee.getX(), this.manatee.getY(0.5D), this.manatee.getZ(), 1, 0.4D, 0.3D, 0.4D, 0.02D);
        }
    }
}
