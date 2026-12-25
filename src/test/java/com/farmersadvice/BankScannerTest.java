package com.farmersadvice;

import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class BankScannerTest
{
    @Test public void countsCanonicalItemsAndIgnoresEmptySlotsAndPlaceholders()
    {
        Item[] items = {new Item(ItemID.PLANTPOT_WILLOW_SAPLING, 2), new Item(987654, 3),
            new Item(ItemID.PLANTPOT_OAK_SAPLING, 0), new Item(13736, 1), new Item(-1, 0)};
        Map<Integer, Integer> counts = BankScanner.scan(items, id -> id == 13736,
            id -> id == 987654 ? ItemID.PLANTPOT_WILLOW_SAPLING : id == 13736 ? ItemID.PLANTPOT_OAK_SAPLING : id);
        assertEquals(Integer.valueOf(5), counts.get(ItemID.PLANTPOT_WILLOW_SAPLING));
        assertFalse(counts.containsKey(ItemID.PLANTPOT_OAK_SAPLING));
        assertEquals("Willow sapling", CropRecommendation.best(30, counts).name);
    }
}
