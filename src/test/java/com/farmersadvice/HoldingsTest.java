package com.farmersadvice;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class HoldingsTest
{
    @Test public void recommendationsSurviveMovingSaplingsFromBankToInventory()
    {
        int maple = ItemID.PLANTPOT_MAPLE_SAPLING;
        Map<Integer, Integer> bank = new HashMap<>(); bank.put(maple, 5);
        Map<Integer, Integer> inventory = Holdings.inventory(new Item[] {new Item(-1, 0)}, id -> false, id -> id);
        assertEquals("Maple sapling", CropRecommendation.best(47, Holdings.combined(bank, inventory)).name);
        bank.clear();
        inventory = Holdings.inventory(new Item[] {new Item(maple, 1), new Item(maple, 1), new Item(maple, 1),
            new Item(maple, 1), new Item(maple, 1)}, id -> false, id -> id);
        Map<Integer, Integer> available = Holdings.combined(bank, inventory);
        assertEquals(Integer.valueOf(5), available.get(maple));
        assertEquals("Maple sapling", CropRecommendation.best(47, available).name);
        bank.put(maple, 2); inventory.put(maple, 3);
        assertEquals(Integer.valueOf(5), Holdings.combined(bank, inventory).get(maple));
    }

    @Test public void excludesNotedAndEmptyInventoryItems()
    {
        int maple = ItemID.PLANTPOT_MAPLE_SAPLING;
        Map<Integer, Integer> inventory = Holdings.inventory(new Item[] {
            new Item(maple, 1), new Item(987654, 5), new Item(-1, 0), new Item(maple, 0)
        }, id -> id == 987654, id -> id == 987654 ? maple : id);
        assertEquals(Integer.valueOf(1), Holdings.combined(Collections.emptyMap(), inventory).get(maple));
    }
    @Test public void combinesVaultAsAnIndependentStorageSource()
    {
        int seed = 5318;
        java.util.Map<Integer, Integer> combined = Holdings.combined(
            java.util.Collections.singletonMap(seed, 2), java.util.Collections.singletonMap(seed, 1),
            java.util.Collections.singletonMap(seed, 4));
        assertEquals(Integer.valueOf(7), combined.get(seed));
    }
    @Test public void transfersInvalidateOnlyTheOtherStorageSnapshot()
    {
        java.util.Map<Integer, Integer> old = java.util.Collections.singletonMap(5318, 2);
        java.util.Map<Integer, Integer> next = java.util.Collections.singletonMap(5318, 1);
        assertEquals(Holdings.Invalidate.BANK, Holdings.staleStorage(true, old, next, true, false));
        assertEquals(Holdings.Invalidate.VAULT, Holdings.staleStorage(true, old, next, false, true));
        assertEquals(Holdings.Invalidate.NONE, Holdings.staleStorage(true, old, old, true, false));
        assertEquals(Holdings.Invalidate.NONE, Holdings.staleStorage(false, old, next, true, false));
    }
}
