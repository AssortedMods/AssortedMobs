package com.grim3212.assorted.seacreatures.common.entity;

import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;

import java.util.function.IntFunction;

/** The two ways a manatee plays: a barrel roll about its length, or a slow somersault, each over a set number of ticks. */
public enum ManateeRoll {
    NONE(0),
    BARREL(40),
    SOMERSAULT(60);

    private static final IntFunction<ManateeRoll> BY_ID = ByIdMap.continuous(ManateeRoll::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);

    private final int duration;

    ManateeRoll(int duration) {
        this.duration = duration;
    }

    public static ManateeRoll byId(int id) {
        return BY_ID.apply(id);
    }

    /** More barrel rolls than somersaults, as the real ones do more of. */
    public static ManateeRoll random(RandomSource random) {
        return random.nextInt(3) == 0 ? SOMERSAULT : BARREL;
    }

    public int id() {
        return this.ordinal();
    }

    /** How long the whole turn takes, in ticks. */
    public int duration() {
        return this.duration;
    }
}
