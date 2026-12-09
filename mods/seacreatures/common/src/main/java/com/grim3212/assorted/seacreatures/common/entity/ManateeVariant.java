package com.grim3212.assorted.seacreatures.common.entity;

import com.grim3212.assorted.seacreatures.api.SeaCreaturesTags;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;

import java.util.function.IntFunction;

/**
 * Two sea cows in one creature: the manatee of the swamps and milder coasts, with its round paddle of
 * a tail, and the dugong of the warm seas, which has a whale's flukes and a broader snout.
 */
public enum ManateeVariant implements StringRepresentable {
    MANATEE("manatee"),
    DUGONG("dugong");

    public static final Codec<ManateeVariant> CODEC = StringRepresentable.fromEnum(ManateeVariant::values);
    private static final IntFunction<ManateeVariant> BY_ID = ByIdMap.continuous(ManateeVariant::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);

    private final String name;

    ManateeVariant(String name) {
        this.name = name;
    }

    public static ManateeVariant byId(int id) {
        return BY_ID.apply(id);
    }

    /** The dugong where the biome is in {@code assortedseacreatures:dugong_waters}, the manatee anywhere else. */
    public static ManateeVariant forBiome(Holder<Biome> biome) {
        return biome.is(SeaCreaturesTags.Biomes.DUGONG_WATERS) ? DUGONG : MANATEE;
    }

    public int id() {
        return this.ordinal();
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
