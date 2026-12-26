package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Item;

/** Counts immediately usable inventory items separately from the last bank scan. */
final class Holdings
{
    private Holdings() { }

    static Map<Integer, Integer> inventory(Item[] items, IntPredicate isNoted, IntUnaryOperator canonicalize)
    {
        return BankScanner.scan(items, isNoted, canonicalize);
    }

    static Map<Integer, Integer> combined(Map<Integer, Integer> bank, Map<Integer, Integer> inventory)
    {
        Map<Integer, Integer> result = new HashMap<>(bank);
        inventory.forEach((id, count) -> result.merge(id, count, Integer::sum));
        return result;
    }
}
