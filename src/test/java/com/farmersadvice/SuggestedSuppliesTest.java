package com.farmersadvice;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class SuggestedSuppliesTest
{
    private static Set<Integer> ids(java.util.List<SuggestedSupplies.Suggestion> items)
    { return items.stream().map(s -> s.id).collect(Collectors.toSet()); }

    @Test public void allotmentSuggestsAvailableMissingToolsAndOneCompostType()
    {
        Map<Integer, Integer> bank = new HashMap<>();
        for (int id : new int[]{ItemID.DIBBER, ItemID.RAKE, ItemID.SPADE, ItemID.WATERING_CAN_0,
            ItemID.WATERING_CAN_5, ItemID.BUCKET_COMPOST, ItemID.BUCKET_ULTRACOMPOST}) bank.put(id, 1);
        Set<Integer> found = ids(SuggestedSupplies.find(Collections.singleton(FarmType.ALLOTMENT), bank, Collections.emptyMap()));
        assertEquals(Set.of(ItemID.DIBBER, ItemID.RAKE, ItemID.SPADE, ItemID.WATERING_CAN_5, ItemID.BUCKET_ULTRACOMPOST), found);
        assertFalse(found.contains(ItemID.WATERING_CAN_0));
        assertFalse(found.contains(ItemID.BUCKET_COMPOST));
    }
    @Test public void heldAlternativesAreNotSuggestedAndTypesControlTools()
    {
        Map<Integer, Integer> bank = new HashMap<>(); bank.put(ItemID.DIBBER, 1); bank.put(ItemID.WATERING_CAN_8, 1);
        bank.put(ItemID.BUCKET_ULTRACOMPOST, 1); bank.put(ItemID.RAKE, 1);
        Map<Integer, Integer> inventory = new HashMap<>(); inventory.put(ItemID.WATERING_CAN_1, 1);
        inventory.put(ItemID.BUCKET_COMPOST, 1); inventory.put(ItemID.RAKE, 1);
        assertEquals(Collections.singleton(ItemID.DIBBER), ids(SuggestedSupplies.find(
            Arrays.asList(FarmType.HERB, FarmType.ALLOTMENT), bank, inventory)));
        assertTrue(SuggestedSupplies.find(Collections.singleton(FarmType.TREE), bank, inventory).isEmpty());
        assertTrue(SuggestedSupplies.find(Collections.emptySet(), bank, inventory).isEmpty());
    }
}
