package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Session-only raw travel items, scoped to the active RuneLite character profile. */
final class TravelEvidence
{
    final Map<Integer, Integer> bank = new HashMap<>();
    final Map<Integer, Integer> inventory = new HashMap<>();
    final Map<Integer, Integer> worn = new HashMap<>();
    private String profile;

    void selectProfile(String next)
    {
        if (Objects.equals(profile, next)) return;
        bank.clear(); inventory.clear(); worn.clear();
        profile = next;
    }

    void clear()
    {
        bank.clear(); inventory.clear(); worn.clear();
        profile = null;
    }
}
