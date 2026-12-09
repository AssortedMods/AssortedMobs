package com.grim3212.assorted.seacreatures.gametest;

import com.grim3212.assorted.seacreatures.common.entity.Manatee;
import com.grim3212.assorted.seacreatures.common.entity.ManateeMoss;
import com.grim3212.assorted.seacreatures.common.entity.ManateeVariant;
import com.grim3212.assorted.seacreatures.common.entity.SeaCreaturesEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static com.grim3212.assorted.seacreatures.gametest.SeaCreaturesTestSupport.*;

/** The manatee: its breath, its grazing, what it eats and leaves, where it is a dugong, who wears the algae and what a brush does to it, and its play. */
final class ManateeTests {

    private ManateeTests() {
    }

    static void register(BiConsumer<String, Consumer<GameTestHelper>> out) {
        out.accept("manatee_comes_up_for_air", ManateeTests::manateeComesUpForAir);
        out.accept("manatee_grazes_the_seagrass", ManateeTests::manateeGrazesTheSeagrass);
        out.accept("manatees_eat_seagrass_and_breed_true", ManateeTests::manateesEatSeagrassAndBreedTrue);
        out.accept("dugongs_are_the_warm_oceans_manatees", ManateeTests::dugongsAreTheWarmOceansManatees);
        out.accept("stranded_manatee_dries_out", ManateeTests::strandedManateeDriesOut);
        out.accept("algae_grows_on_the_grown", ManateeTests::algaeGrowsOnTheGrown);
        out.accept("a_brush_takes_the_algae_off", ManateeTests::aBrushTakesTheAlgaeOff);
        out.accept("the_algae_grows_back_in_the_water", ManateeTests::theAlgaeGrowsBackInTheWater);
        out.accept("manatee_rolls_over_for_company", ManateeTests::manateeRollsOverForCompany);
    }

    /** A glass-walled pool, {@code depth} blocks of water deep, filling the box. */
    private static void pool(GameTestHelper helper, int depth) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 7, depth, 7)) {
            boolean wall = pos.getX() == 1 || pos.getX() == 7 || pos.getZ() == 1 || pos.getZ() == 7;
            helper.setBlock(pos, wall ? Blocks.GLASS : Blocks.WATER);
        }
    }

    /** Let go at the bottom of five blocks of water with its breath nearly gone: one breath at the top fills it. */
    private static void manateeComesUpForAir(GameTestHelper helper) {
        pool(helper, 5);
        Manatee manatee = helper.spawn(SeaCreaturesEntities.MANATEE.get(), CENTRE);
        manatee.setAirSupply(100);

        helper.succeedWhen(() -> helper.assertValueEqual(manatee.getAirSupply(), manatee.getMaxAirSupply(), "a manatee's breath after it was short of one"));
    }

    /** Seagrass in a corner of the pool, and a manatee told to go and graze: it gets there and noses down, and the seagrass is still there. */
    private static void manateeGrazesTheSeagrass(GameTestHelper helper) {
        pool(helper, 3);
        BlockPos bed = new BlockPos(5, 1, 5);
        helper.setBlock(bed, Blocks.SEAGRASS);
        Manatee manatee = helper.spawn(SeaCreaturesEntities.MANATEE.get(), new BlockPos(3, 2, 3));
        manatee.graze();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(manatee.isGrazing(), "the manatee has not started grazing"))
                .thenExecute(() -> {
                    helper.assertTrue(helper.absolutePos(bed).closerToCenterThan(manatee.position(), 2.0D), "the manatee is grazing " + Math.sqrt(helper.absolutePos(bed).distToCenterSqr(manatee.position())) + " blocks from the seagrass");
                    helper.assertBlockPresent(Blocks.SEAGRASS, bed);
                })
                .thenSucceed();
    }

    /** Seagrass and nothing else; a calf of two dugongs is a dugong, and stays one across a save; no fish in it, only leather. */
    private static void manateesEatSeagrassAndBreedTrue(GameTestHelper helper) {
        Manatee cow = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE.west(2));
        Manatee bull = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE.east(2));
        helper.assertTrue(cow.isFood(new ItemStack(Items.SEAGRASS)), "a manatee turns down seagrass");
        helper.assertFalse(cow.isFood(new ItemStack(Items.COD)), "a manatee eats cod");
        helper.assertFalse(cow.removeWhenFarAway(10000.0D), "a manatee despawns once a player walks off");

        cow.setVariant(ManateeVariant.DUGONG);
        bull.setVariant(ManateeVariant.DUGONG);
        helper.assertTrue(cow.getBreedOffspring(helper.getLevel(), bull) instanceof Manatee calf && calf.getVariant() == ManateeVariant.DUGONG, "two dugongs did not make a dugong");
        helper.assertValueEqual(afterReload(helper, cow, SeaCreaturesEntities.MANATEE.get()).getVariant(), ManateeVariant.DUGONG, "a dugong's variant after a reload");

        String table = readJson(helper, "/data/assortedseacreatures/loot_table/entities/manatee.json").toString();
        helper.assertTrue(table.contains("\"minecraft:leather\""), "a manatee drops no leather");
        for (String never : new String[]{"cod", "salmon", "raw_fish"}) {
            helper.assertFalse(table.contains(never), "a manatee drops " + never);
        }
        helper.succeed();
    }

    /** The variant's own question of a biome, asked of the biomes themselves. */
    private static void dugongsAreTheWarmOceansManatees(GameTestHelper helper) {
        HolderLookup.RegistryLookup<Biome> biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        helper.assertValueEqual(ManateeVariant.forBiome(biomes.getOrThrow(Biomes.WARM_OCEAN)), ManateeVariant.DUGONG, "what spawns in the warm ocean");
        for (ResourceKey<Biome> manatee : List.of(Biomes.LUKEWARM_OCEAN, Biomes.MANGROVE_SWAMP, Biomes.SWAMP, Biomes.RIVER)) {
            helper.assertValueEqual(ManateeVariant.forBiome(biomes.getOrThrow(manatee)), ManateeVariant.MANATEE, "what spawns in " + manatee.identifier());
        }
        helper.succeed();
    }

    /** On the dry floor of the box with its two minutes already up: it starts to lose health, as a dolphin would. */
    private static void strandedManateeDriesOut(GameTestHelper helper) {
        Manatee manatee = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE);
        manatee.setMoistness(1);

        helper.succeedWhen(() -> helper.assertTrue(manatee.getHealth() < manatee.getMaxHealth(), "a manatee out of the water is none the worse"));
    }

    /** A coat of algae stays through a save, a calf is born without one, and a calf spawned in place gets none either. */
    private static void algaeGrowsOnTheGrown(GameTestHelper helper) {
        Manatee mossy = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE.west(2));
        Manatee mate = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE.east(2));
        mossy.setMoss(ManateeMoss.HEAVY);
        mate.setMoss(ManateeMoss.LIGHT);
        helper.assertValueEqual(afterReload(helper, mossy, SeaCreaturesEntities.MANATEE.get()).getMoss(), ManateeMoss.HEAVY, "a mossy manatee's coat after a reload");
        helper.assertTrue(mossy.getBreedOffspring(helper.getLevel(), mate) instanceof Manatee calf && calf.getMoss() == ManateeMoss.NONE, "a calf was born with algae on it");

        Manatee young = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE);
        young.setBaby(true);
        young.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(young.blockPosition()), EntitySpawnReason.SPAWN_ITEM_USE, null);
        helper.assertValueEqual(young.getMoss(), ManateeMoss.NONE, "the algae on a calf from an egg");
        helper.succeed();
    }

    /**
     * A brush on a heavy coat drops a moss block and leaves a light one, on a light coat drops seagrass and leaves none,
     * wearing the brush each time; a clean one and a calf are left alone, and both tables are shipped.
     */
    private static void aBrushTakesTheAlgaeOff(GameTestHelper helper) {
        Manatee mossy = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE);
        mossy.setMoss(ManateeMoss.HEAVY);
        ServerPlayer player = standingPlayer(helper, CENTRE.south(2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));

        helper.assertTrue(mossy.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(), "a brush did nothing to a heavy coat");
        helper.assertValueEqual(mossy.getMoss(), ManateeMoss.LIGHT, "the coat after one brushing");
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 16, "the wear on the brush after one go");
        helper.assertTrue(mossy.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(), "a brush did nothing to a light coat");
        helper.assertValueEqual(mossy.getMoss(), ManateeMoss.NONE, "the coat after two brushings");
        helper.assertFalse(mossy.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(), "a brush took something off a clean manatee");

        Manatee calf = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), CENTRE.west(2));
        calf.setBaby(true);
        calf.setMoss(ManateeMoss.HEAVY);
        helper.assertFalse(calf.brushOffMoss(player, player.getMainHandItem()), "a calf was brushed");

        for (String table : new String[]{"manatee_heavy", "manatee_light"}) {
            helper.assertTrue(resourceExists("/data/assortedseacreatures/loot_table/brush/" + table + ".json"), "no brush/" + table + " loot table is shipped");
        }
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(Items.MOSS_BLOCK, CENTRE, 3.0D);
            helper.assertItemEntityPresent(Items.SEAGRASS, CENTRE, 3.0D);
        });
    }

    /** With its growth hurried, a grown one in the water goes from clean to light to heavy and no further; a calf in the water stays clean. */
    private static void theAlgaeGrowsBackInTheWater(GameTestHelper helper) {
        pool(helper, 3);
        Manatee grown = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), new BlockPos(3, 2, 3));
        Manatee calf = helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), new BlockPos(5, 2, 5));
        calf.setBaby(true);
        grown.setMossGrowth(1);
        calf.setMossGrowth(1);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(grown.getMoss(), ManateeMoss.LIGHT, "the coat after its first growth"))
                .thenExecute(() -> grown.setMossGrowth(1))
                .thenWaitUntil(() -> helper.assertValueEqual(grown.getMoss(), ManateeMoss.HEAVY, "the coat after its second growth"))
                .thenExecute(() -> grown.setMossGrowth(1))
                .thenExecuteAfter(5, () -> {
                    helper.assertValueEqual(grown.getMoss(), ManateeMoss.HEAVY, "a heavy coat given time to grow");
                    helper.assertValueEqual(calf.getMoss(), ManateeMoss.NONE, "the algae on a calf given time to grow");
                })
                .thenSucceed();
    }

    /** Told to play beside another manatee, one rolls, and is done rolling again within the roll's own time. */
    private static void manateeRollsOverForCompany(GameTestHelper helper) {
        pool(helper, 3);
        Manatee player = helper.spawn(SeaCreaturesEntities.MANATEE.get(), new BlockPos(3, 2, 4));
        helper.spawnWithNoFreeWill(SeaCreaturesEntities.MANATEE.get(), new BlockPos(5, 2, 4));
        player.play();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(player.isRolling(), "the manatee has not started to roll"))
                .thenWaitUntil(() -> helper.assertFalse(player.isRolling(), "the manatee is still rolling"))
                .thenSucceed();
    }
}
