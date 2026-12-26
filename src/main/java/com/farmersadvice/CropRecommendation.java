package com.farmersadvice;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

final class CropRecommendation
{
    // XP includes planting plus health-check XP for a surviving tree.
    static final List<CropRecommendation> TREES = Arrays.asList(
        new CropRecommendation("Oak sapling", ItemID.PLANTPOT_OAK_SAPLING, 15, 481.3),
        new CropRecommendation("Willow sapling", ItemID.PLANTPOT_WILLOW_SAPLING, 30, 1481.5),
        new CropRecommendation("Maple sapling", ItemID.PLANTPOT_MAPLE_SAPLING, 45, 3448.4),
        new CropRecommendation("Yew sapling", ItemID.PLANTPOT_YEW_SAPLING, 60, 7150.9),
        new CropRecommendation("Magic sapling", ItemID.PLANTPOT_MAGIC_TREE_SAPLING, 75, 13913.8));
    final String name;
    final int itemId, level;
    final double xp;
    CropRecommendation(String name, int itemId, int level, double xp)
    {
        this.name = name; this.itemId = itemId; this.level = level; this.xp = xp;
    }
    static CropRecommendation best(int level, Map<Integer, Integer> bank)
    {
        CropRecommendation best = null;
        for (CropRecommendation crop : TREES)
            if (crop.level <= level && bank.getOrDefault(crop.itemId, 0) > 0 && (best == null || crop.xp > best.xp))
                best = crop;
        return best;
    }
}
