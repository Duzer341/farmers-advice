package com.farmersadvice;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RunOptionTest
{
    @Test public void nearbyAllotmentsAreSeparateChoicesAndDisabledOrDistantPatchesStaySeparate()
    {
        Map<Integer, Integer> holdings = new HashMap<>();
        holdings.put(ItemID.GUAM_SEED, 1);
        holdings.put(ItemID.POTATO_SEED, 6);
        Set<String> enabled = new HashSet<>();
        Collections.addAll(enabled, "FALADOR_HERB", "FALADOR_ALLOTMENT_NW", "FALADOR_ALLOTMENT_SE", "CATHERBY_ALLOTMENT_N");
        FarmPatch herb = FarmPatch.all().stream().filter(p -> p.id.equals("FALADOR_HERB")).findFirst().get();
        FarmCrop crop = FarmCropCatalog.best(FarmType.HERB, 20, holdings);
        List<RunOption> options = RunOption.find(herb.point, crop, 20, holdings, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), Collections.emptyMap(), FarmPatch.all(), 50);
        assertEquals(3, options.size());
        assertEquals(2, options.stream().filter(o -> o.nearby).count());
        assertTrue(options.stream().filter(o -> o.id.equals("CATHERBY_ALLOTMENT_N")).findFirst().get().unknown);
        assertFalse(options.stream().anyMatch(o -> o.id.equals("FALADOR_FLOWER")));
        assertEquals(3, options.stream().filter(o -> o.nearby).findFirst().get().crop.quantity);
        List<RunOption> tight = RunOption.find(herb.point, crop, 20, holdings, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), Collections.emptyMap(), FarmPatch.all(), 1);
        assertEquals(0, tight.stream().filter(o -> o.nearby).count());
    }
}
