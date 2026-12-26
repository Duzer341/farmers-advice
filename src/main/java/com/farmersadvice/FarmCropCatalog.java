package com.farmersadvice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

/** XP comparison uses a healthy patch, one harvested item where yield varies. */
final class FarmCropCatalog
{
    private static final List<FarmCrop> CROPS = build();
    static List<FarmCrop> all() { return CROPS; }
    static FarmCrop best(FarmType type, int level, Map<Integer, Integer> bank)
    {
        FarmCrop best = null;
        for (FarmCrop crop : CROPS)
            if (crop.type == type && level >= crop.level && bank.getOrDefault(crop.itemId, 0) >= crop.quantity
                && (best == null || crop.xpScore > best.xpScore)) best = crop;
        return best;
    }
    private static void add(List<FarmCrop> crops, FarmType type, String name, int id, int level, int quantity, double xp)
    { crops.add(new FarmCrop(type, name, id, level, quantity, xp)); }
    private static List<FarmCrop> build()
    {
        List<FarmCrop> crops = new ArrayList<>();
        add(crops, FarmType.ALLOTMENT, "Potato seed", ItemID.POTATO_SEED, 1, 3, 17.0);
        add(crops, FarmType.ALLOTMENT, "Onion seed", ItemID.ONION_SEED, 5, 3, 20.0);
        add(crops, FarmType.ALLOTMENT, "Cabbage seed", ItemID.CABBAGE_SEED, 7, 3, 21.5);
        add(crops, FarmType.ALLOTMENT, "Tomato seed", ItemID.TOMATO_SEED, 12, 3, 26.5);
        add(crops, FarmType.ALLOTMENT, "Sweetcorn seed", ItemID.SWEETCORN_SEED, 20, 3, 36.0);
        add(crops, FarmType.ALLOTMENT, "Strawberry seed", ItemID.STRAWBERRY_SEED, 31, 3, 55.0);
        add(crops, FarmType.ALLOTMENT, "Watermelon seed", ItemID.WATERMELON_SEED, 47, 3, 103.0);
        add(crops, FarmType.ALLOTMENT, "Snape grass seed", ItemID.SNAPE_GRASS_SEED, 61, 3, 164.0);
        add(crops, FarmType.FLOWER, "Marigold seed", ItemID.MARIGOLD_SEED, 2, 1, 55.5);
        add(crops, FarmType.FLOWER, "Rosemary seed", ItemID.ROSEMARY_SEED, 11, 1, 78.5);
        add(crops, FarmType.FLOWER, "Nasturtium seed", ItemID.NASTURTIUM_SEED, 24, 1, 130.5);
        add(crops, FarmType.FLOWER, "Woad seed", ItemID.WOAD_SEED, 25, 1, 136.0);
        add(crops, FarmType.FLOWER, "Limpwurt seed", ItemID.LIMPWURT_SEED, 26, 1, 141.5);
        add(crops, FarmType.FLOWER, "White lily seed", ItemID.WHITE_LILY_SEED, 58, 1, 292.0);
        add(crops, FarmType.HERB, "Guam seed", ItemID.GUAM_SEED, 9, 1, 23.5);
        add(crops, FarmType.HERB, "Marrentill seed", ItemID.MARRENTILL_SEED, 14, 1, 28.5);
        add(crops, FarmType.HERB, "Tarromin seed", ItemID.TARROMIN_SEED, 19, 1, 34.0);
        add(crops, FarmType.HERB, "Harralander seed", ItemID.HARRALANDER_SEED, 26, 1, 45.5);
        add(crops, FarmType.HERB, "Ranarr seed", ItemID.RANARR_SEED, 32, 1, 57.5);
        add(crops, FarmType.HERB, "Toadflax seed", ItemID.TOADFLAX_SEED, 38, 1, 72.5);
        add(crops, FarmType.HERB, "Irit seed", ItemID.IRIT_SEED, 44, 1, 91.5);
        add(crops, FarmType.HERB, "Avantoe seed", ItemID.AVANTOE_SEED, 50, 1, 116.0);
        add(crops, FarmType.HERB, "Kwuarm seed", ItemID.KWUARM_SEED, 56, 1, 147.0);
        add(crops, FarmType.HERB, "Snapdragon seed", ItemID.SNAPDRAGON_SEED, 62, 1, 186.0);
        add(crops, FarmType.HERB, "Huasca seed", ItemID.HUASCA_SEED, 65, 1, 196.5);
        add(crops, FarmType.HERB, "Cadantine seed", ItemID.CADANTINE_SEED, 67, 1, 226.5);
        add(crops, FarmType.HERB, "Lantadyme seed", ItemID.LANTADYME_SEED, 73, 1, 286.0);
        add(crops, FarmType.HERB, "Dwarf weed seed", ItemID.DWARF_WEED_SEED, 79, 1, 362.5);
        add(crops, FarmType.HERB, "Torstol seed", ItemID.TORSTOL_SEED, 85, 1, 424.0);
        add(crops, FarmType.HOPS, "Barley seed", ItemID.BARLEY_SEED, 3, 4, 18.0);
        add(crops, FarmType.HOPS, "Hammerstone seed", ItemID.HAMMERSTONE_HOP_SEED, 4, 4, 19.0);
        add(crops, FarmType.HOPS, "Asgarnian seed", ItemID.ASGARNIAN_HOP_SEED, 8, 4, 22.9);
        add(crops, FarmType.HOPS, "Jute seed", ItemID.JUTE_SEED, 13, 3, 27.5);
        add(crops, FarmType.HOPS, "Yanillian seed", ItemID.YANILLIAN_HOP_SEED, 16, 4, 30.5);
        add(crops, FarmType.HOPS, "Flax seed", ItemID.FLAX_SEED, 18, 3, 33.5);
        add(crops, FarmType.HOPS, "Krandorian seed", ItemID.KRANDORIAN_HOP_SEED, 21, 4, 37.0);
        add(crops, FarmType.HOPS, "Wildblood seed", ItemID.WILDBLOOD_HOP_SEED, 28, 4, 49.0);
        add(crops, FarmType.HOPS, "Hemp seed", ItemID.HEMP_SEED, 37, 3, 70.0);
        add(crops, FarmType.HOPS, "Cotton seed", ItemID.COTTON_SEED, 71, 3, 154.0);
        add(crops, FarmType.BUSH, "Redberry seed", ItemID.REDBERRY_BUSH_SEED, 10, 1, 80.0);
        add(crops, FarmType.BUSH, "Cadavaberry seed", ItemID.CADAVABERRY_BUSH_SEED, 22, 1, 127.5);
        add(crops, FarmType.BUSH, "Dwellberry seed", ItemID.DWELLBERRY_BUSH_SEED, 36, 1, 221.0);
        add(crops, FarmType.BUSH, "Jangerberry seed", ItemID.JANGERBERRY_BUSH_SEED, 48, 1, 354.0);
        add(crops, FarmType.BUSH, "Whiteberry seed", ItemID.WHITEBERRY_BUSH_SEED, 59, 1, 544.5);
        add(crops, FarmType.BUSH, "Poison ivy seed", ItemID.POISONIVY_BUSH_SEED, 70, 1, 840.0);
        add(crops, FarmType.TREE, "Oak sapling", ItemID.PLANTPOT_OAK_SAPLING, 15, 1, 481.3);
        add(crops, FarmType.TREE, "Willow sapling", ItemID.PLANTPOT_WILLOW_SAPLING, 30, 1, 1481.5);
        add(crops, FarmType.TREE, "Maple sapling", ItemID.PLANTPOT_MAPLE_SAPLING, 45, 1, 3448.4);
        add(crops, FarmType.TREE, "Yew sapling", ItemID.PLANTPOT_YEW_SAPLING, 60, 1, 7150.9);
        add(crops, FarmType.TREE, "Magic sapling", ItemID.PLANTPOT_MAGIC_TREE_SAPLING, 75, 1, 13913.8);
        add(crops, FarmType.FRUIT_TREE, "Apple sapling", ItemID.PLANTPOT_APPLE_SAPLING, 27, 1, 1272.5);
        add(crops, FarmType.FRUIT_TREE, "Banana sapling", ItemID.PLANTPOT_BANANA_SAPLING, 33, 1, 1841.5);
        add(crops, FarmType.FRUIT_TREE, "Orange sapling", ItemID.PLANTPOT_ORANGE_SAPLING, 39, 1, 2586.7);
        add(crops, FarmType.FRUIT_TREE, "Curry sapling", ItemID.PLANTPOT_CURRY_SAPLING, 42, 1, 3036.9);
        add(crops, FarmType.FRUIT_TREE, "Pineapple sapling", ItemID.PLANTPOT_PINEAPPLE_SAPLING, 51, 1, 4791.7);
        add(crops, FarmType.FRUIT_TREE, "Papaya sapling", ItemID.PLANTPOT_PAPAYA_SAPLING, 57, 1, 6380.4);
        add(crops, FarmType.FRUIT_TREE, "Palm sapling", ItemID.PLANTPOT_PALM_SAPLING, 68, 1, 10509.6);
        add(crops, FarmType.FRUIT_TREE, "Dragonfruit sapling", ItemID.PLANTPOT_DRAGONFRUIT_SAPLING, 81, 1, 17895.0);
        add(crops, FarmType.HARDWOOD_TREE, "Teak sapling", ItemID.PLANTPOT_TEAK_SAPLING, 35, 1, 7325.0);
        add(crops, FarmType.HARDWOOD_TREE, "Mahogany sapling", ItemID.PLANTPOT_MAHOGANY_SAPLING, 55, 1, 15783.0);
        add(crops, FarmType.HARDWOOD_TREE, "Camphor sapling", ItemID.PLANTPOT_CAMPHOR_SAPLING, 66, 1, 17928.0);
        add(crops, FarmType.HARDWOOD_TREE, "Ironwood sapling", ItemID.PLANTPOT_IRONWOOD_SAPLING, 80, 1, 20525.0);
        add(crops, FarmType.HARDWOOD_TREE, "Rosewood sapling", ItemID.PLANTPOT_ROSEWOOD_SAPLING, 92, 1, 23352.0);
        add(crops, FarmType.CACTUS, "Cactus seed", ItemID.CACTUS_SEED, 55, 1, 465.5);
        add(crops, FarmType.CACTUS, "Potato cactus seed", ItemID.POTATO_CACTUS_SEED, 64, 1, 366.0);
        add(crops, FarmType.MUSHROOM, "Mushroom spore", ItemID.MUSHROOM_SEED, 53, 1, 119.2);
        add(crops, FarmType.BELLADONNA, "Belladonna seed", ItemID.BELLADONNA_SEED, 63, 1, 603);
        add(crops, FarmType.CALQUAT, "Calquat sapling", ItemID.PLANTPOT_CALQUAT_SAPLING, 72, 1, 12274);
        add(crops, FarmType.SPIRIT_TREE, "Spirit sapling", ItemID.PLANTPOT_SPIRIT_TREE_SAPLING, 83, 1, 19501.3);
        add(crops, FarmType.SEAWEED, "Seaweed spore", ItemID.SEAWEED_SEED, 23, 1, 40);
        add(crops, FarmType.GRAPES, "Grape seed", ItemID.GRAPE_SEED, 36, 1, 696.5);
        add(crops, FarmType.CELASTRUS, "Celastrus sapling", ItemID.PLANTPOT_CELASTRUS_TREE_SAPLING, 85, 1, 14357.5);
        add(crops, FarmType.REDWOOD, "Redwood sapling", ItemID.PLANTPOT_REDWOOD_TREE_SAPLING, 90, 1, 22680);
        add(crops, FarmType.HESPORI, "Hespori seed", ItemID.HESPORI_SEED, 65, 1, 12662);
        add(crops, FarmType.ANIMA, "Attas seed", ItemID.ATTAS_SEED, 76, 1, 100.0);
        add(crops, FarmType.ANIMA, "Iasor seed", ItemID.IASOR_SEED, 76, 1, 100.0);
        add(crops, FarmType.ANIMA, "Kronos seed", ItemID.KRONOS_SEED, 76, 1, 100.0);
        add(crops, FarmType.CRYSTAL_TREE, "Crystal sapling", ItemID.PLANTPOT_CRYSTAL_TREE_SAPLING, 74, 1, 13366);
        add(crops, FarmType.CORAL, "Elkhorn frag", ItemID.CORAL_ELKHORN_FRAG, 28, 1, 44.5);
        add(crops, FarmType.CORAL, "Pillar frag", ItemID.CORAL_PILLAR_FRAG, 52, 1, 112.5);
        add(crops, FarmType.CORAL, "Umbral frag", ItemID.CORAL_UMBRAL_FRAG, 77, 1, 295.0);
        return Collections.unmodifiableList(crops);
    }
}
