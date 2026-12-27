package com.farmersadvice;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;
import static org.junit.Assert.*;

public class RecommendedPatchesTest
{
    @Test public void clustersRequireExplicitTravelChoicesAndReferToRealPatches()
    {
        assertTrue(RecommendedPatches.others(false, false, false).isEmpty());
        Set<String> fairy = RecommendedPatches.others(true, false, false);
        assertEquals(5, fairy.size());
        assertTrue(fairy.contains("CANIFIS_MUSHROOM"));
        assertTrue(fairy.contains("PORT_PHASMATYS_HERB"));
        assertFalse(fairy.contains("FALADOR_HERB"));
        Set<String> ring = RecommendedPatches.others(false, true, false);
        assertEquals(4, ring.size());
        assertTrue(ring.contains("FALADOR_HERB"));
        assertTrue(ring.contains("FALADOR_ALLOTMENT_NW"));
        assertTrue(ring.contains("FALADOR_ALLOTMENT_SE"));
        assertTrue(ring.contains("FALADOR_FLOWER"));
        Set<String> all = RecommendedPatches.others(true, true, true);
        assertEquals(13, all.size());
        assertTrue(all.contains("CATHERBY_HERB"));
        Set<String> known = FarmPatch.all().stream().filter(p -> p.point != null).map(p -> p.id).collect(Collectors.toSet());
        assertTrue(known.containsAll(all));
    }
}
