package com.farmersadvice;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

/** Optional bank supplies; inventory and bank maps have already been scanned for placeholders and notes. */
final class SuggestedSupplies
{
    static final class Suggestion
    {
        final String label;
        final int id;
        Suggestion(String label, int id) { this.label = label; this.id = id; }
    }
    private static final int[] WATER = {ItemID.WATERING_CAN_8, ItemID.WATERING_CAN_7, ItemID.WATERING_CAN_6,
        ItemID.WATERING_CAN_5, ItemID.WATERING_CAN_4, ItemID.WATERING_CAN_3, ItemID.WATERING_CAN_2, ItemID.WATERING_CAN_1};
    private static final int[] COMPOST = {ItemID.BUCKET_ULTRACOMPOST, ItemID.BUCKET_SUPERCOMPOST, ItemID.BUCKET_COMPOST};
    private SuggestedSupplies() { }

    static List<Suggestion> find(Collection<FarmType> types, Map<Integer, Integer> bank, Map<Integer, Integer> inventory)
    {
        List<Suggestion> result = new ArrayList<>();
        if (types.isEmpty()) return result;
        add(result, "Rake", bank, inventory, ItemID.RAKE);
        add(result, "Spade", bank, inventory, ItemID.SPADE);
        if (types.stream().anyMatch(SuggestedSupplies::usesDibber))
            add(result, "Seed dibber", bank, inventory, ItemID.DIBBER);
        if (types.contains(FarmType.ALLOTMENT) || types.contains(FarmType.FLOWER) || types.contains(FarmType.HOPS))
            add(result, "Watering can", bank, inventory, WATER);
        add(result, "Compost", bank, inventory, COMPOST);
        return result;
    }
    private static boolean usesDibber(FarmType type)
    { return type == FarmType.ALLOTMENT || type == FarmType.FLOWER || type == FarmType.HERB || type == FarmType.HOPS || type == FarmType.BUSH; }
    private static void add(List<Suggestion> result, String name, Map<Integer, Integer> bank, Map<Integer, Integer> inventory, int... alternatives)
    {
        for (int id : alternatives) if (inventory.getOrDefault(id, 0) > 0) return;
        for (int id : alternatives) if (bank.getOrDefault(id, 0) > 0) { result.add(new Suggestion(name, id)); return; }
    }
}
