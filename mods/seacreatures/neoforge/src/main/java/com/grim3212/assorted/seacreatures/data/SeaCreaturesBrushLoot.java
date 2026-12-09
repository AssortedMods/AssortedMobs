package com.grim3212.assorted.seacreatures.data;

import com.grim3212.assorted.seacreatures.common.loot.SeaCreaturesLootTables;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** What a brush takes off a manatee, rolled the way the armadillo's scute is: a heavy coat is worth a moss block, a light one some seagrass. */
public class SeaCreaturesBrushLoot implements LootTableSubProvider {

    private final LootTableSubProvider.Context context;

    public SeaCreaturesBrushLoot(LootTableSubProvider.Context context) {
        this.context = context;
    }

    @Override
    public void run() {
        this.context.accept(SeaCreaturesLootTables.MANATEE_BRUSH_HEAVY, this.one(Items.MOSS_BLOCK));
        this.context.accept(SeaCreaturesLootTables.MANATEE_BRUSH_LIGHT, this.one(Items.SEAGRASS));
    }

    private LootTable.Builder one(ItemLike item) {
        return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1)).add(LootItem.lootTableItem(item)));
    }
}
