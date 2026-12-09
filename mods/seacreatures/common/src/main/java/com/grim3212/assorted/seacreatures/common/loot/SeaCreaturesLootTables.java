package com.grim3212.assorted.seacreatures.common.loot;

import com.grim3212.assorted.seacreatures.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** The loot tables this part rolls itself, beyond what its creatures drop when they die. */
public class SeaCreaturesLootTables {

    /** What a brush takes off a lightly mossed manatee, and what it takes off a heavily mossed one. */
    public static final ResourceKey<LootTable> MANATEE_BRUSH_LIGHT = create("brush/manatee_light");
    public static final ResourceKey<LootTable> MANATEE_BRUSH_HEAVY = create("brush/manatee_heavy");

    private static ResourceKey<LootTable> create(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
    }
}
