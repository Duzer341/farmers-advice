package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.IntPredicate;
import net.runelite.api.Item;

final class BankScanner
{
    static Map<Integer, Integer> scan(Item[] items, IntPredicate isPlaceholder, IntUnaryOperator canonicalize)
    {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Item item : items)
        {
            if (item.getId() > 0 && item.getQuantity() > 0 && !isPlaceholder.test(item.getId()))
                counts.merge(canonicalize.applyAsInt(item.getId()), item.getQuantity(), Integer::sum);
        }
        return counts;
    }
}
