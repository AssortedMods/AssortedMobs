package com.grim3212.assorted.seacreatures.common.entity;

import com.mojang.serialization.Codec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * The coat of algae a sea cow picks up with age: none, a few patches on the back, or most of it green.
 * Separate from the variant, since a dugong grows one as readily as a manatee.
 */
public enum ManateeMoss implements StringRepresentable {
    NONE("none"),
    LIGHT("light"),
    HEAVY("heavy");

    public static final Codec<ManateeMoss> CODEC = StringRepresentable.fromEnum(ManateeMoss::values);
    private static final IntFunction<ManateeMoss> BY_ID = ByIdMap.continuous(ManateeMoss::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);

    private final String name;

    ManateeMoss(String name) {
        this.name = name;
    }

    public static ManateeMoss byId(int id) {
        return BY_ID.apply(id);
    }

    /** What a grown one spawns with: half are clean, and of the rest more carry a little than a lot. */
    public static ManateeMoss random(RandomSource random) {
        float roll = random.nextFloat();
        return roll < 0.5F ? NONE : roll < 0.8F ? LIGHT : HEAVY;
    }

    public int id() {
        return this.ordinal();
    }

    /** The coat after more has grown; heavy stays heavy. */
    public ManateeMoss thicker() {
        return this == NONE ? LIGHT : HEAVY;
    }

    /** The coat after a brushing; none stays none. */
    public ManateeMoss thinner() {
        return this == HEAVY ? LIGHT : NONE;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
