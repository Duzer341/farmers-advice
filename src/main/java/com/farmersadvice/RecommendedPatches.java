package com.farmersadvice;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Optional farm clusters, enabled only for travel the player explicitly confirms. */
final class RecommendedPatches
{
    private static void addCluster(Set<String> result, String location)
    {
        switch (location)
        {
            case "FALADOR":
                Collections.addAll(result, "FALADOR_HERB", "FALADOR_FLOWER", "FALADOR_ALLOTMENT_NW", "FALADOR_ALLOTMENT_SE");
                break;
            case "PORT_PHASMATYS":
                Collections.addAll(result, "PORT_PHASMATYS_HERB", "PORT_PHASMATYS_FLOWER", "PORT_PHASMATYS_ALLOTMENT_NW", "PORT_PHASMATYS_ALLOTMENT_SE");
                break;
            case "CATHERBY":
                Collections.addAll(result, "CATHERBY_HERB", "CATHERBY_FLOWER", "CATHERBY_ALLOTMENT_N", "CATHERBY_ALLOTMENT_S");
                break;
            default: throw new IllegalArgumentException("Unknown farm cluster");
        }
    }

    static Set<String> others(boolean fairyRings, boolean explorersRing, boolean catherbyTeleport)
    {
        Set<String> result = new HashSet<>();
        if (fairyRings) { result.add("CANIFIS_MUSHROOM"); addCluster(result, "PORT_PHASMATYS"); }
        if (explorersRing) addCluster(result, "FALADOR");
        if (catherbyTeleport) addCluster(result, "CATHERBY");
        return result;
    }
}
