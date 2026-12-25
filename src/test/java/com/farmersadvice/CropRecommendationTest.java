package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class CropRecommendationTest
{
    @Test public void respectsLevelAvailabilityAndXp()
    {
        Map<Integer, Integer> bank = new HashMap<>();
        bank.put(ItemID.PLANTPOT_OAK_SAPLING, 1);
        bank.put(ItemID.PLANTPOT_WILLOW_SAPLING, 1);
        assertNull(CropRecommendation.best(14, bank));
        assertEquals("Oak sapling", CropRecommendation.best(29, bank).name);
        assertEquals("Willow sapling", CropRecommendation.best(30, bank).name);
        bank.put(ItemID.PLANTPOT_WILLOW_SAPLING, 0);
        assertEquals("Oak sapling", CropRecommendation.best(99, bank).name);
    }
}
