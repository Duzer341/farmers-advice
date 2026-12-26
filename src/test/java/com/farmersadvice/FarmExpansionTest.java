package com.farmersadvice;

import com.farmersadvice.tracking.FarmObservation;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class FarmExpansionTest
{
    private static final long NOW = 1_700_000_000L;
    @Test public void recommendationsRespectLevelBankQuantityAndXp()
    {
        Map<Integer, Integer> bank = new HashMap<>();
        bank.put(ItemID.POTATO_SEED, 3);
        bank.put(ItemID.WATERMELON_SEED, 2);
        assertEquals("Potato seed", FarmCropCatalog.best(FarmType.ALLOTMENT, 99, bank).name);
        bank.put(ItemID.WATERMELON_SEED, 3);
        assertEquals("Potato seed", FarmCropCatalog.best(FarmType.ALLOTMENT, 46, bank).name);
        assertEquals("Watermelon seed", FarmCropCatalog.best(FarmType.ALLOTMENT, 47, bank).name);
        bank.put(ItemID.CACTUS_SEED, 1); bank.put(ItemID.POTATO_CACTUS_SEED, 1);
        assertEquals("Cactus seed", FarmCropCatalog.best(FarmType.CACTUS, 99, bank).name);
        bank.put(ItemID.PLANTPOT_MAPLE_SAPLING, 4);
        assertEquals("Maple sapling", CropRecommendation.best(47, bank).name);
    }
    @Test public void decodesHerbAllotmentAndHardwoodObservations()
    {
        FarmObservation herb = FarmObservation.read(FarmType.HERB.implementation, "32:" + NOW, NOW, true, null);
        assertEquals(FarmObservation.State.GROWING, herb.state);
        assertEquals("Ranarr", herb.crop);
        assertEquals(FarmObservation.State.READY, FarmObservation.read(FarmType.HERB.implementation, "36:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.EMPTY, FarmObservation.read(FarmType.ALLOTMENT.implementation, "3:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.WEEDS, FarmObservation.read(FarmType.ALLOTMENT.implementation, "0:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.MATURE, FarmObservation.read(FarmType.HARDWOOD_TREE.implementation, "15:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.DEAD, FarmObservation.read(FarmType.HARDWOOD_TREE.implementation, "24:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.DEAD, FarmObservation.read(FarmType.ANIMA.implementation, "16:" + NOW, NOW, true, null).state);
        assertEquals(FarmObservation.State.UNKNOWN, FarmObservation.read(FarmType.HERB.implementation, "bad", NOW, true, null).state);
    }
    @Test public void staleObservationsArePredictedButNeverClaimConfirmedReady()
    {
        FarmObservation growing = FarmObservation.read(FarmType.HERB.implementation, "32:" + NOW, NOW, true, null);
        FarmObservation refreshed = FarmObservation.read(FarmType.HERB.implementation, "32:" + (NOW+300), NOW+300, true, growing);
        assertEquals(growing.estimateAt, refreshed.estimateAt);
        FarmObservation due = FarmObservation.read(FarmType.HERB.implementation, "32:" + NOW, growing.estimateAt, true, growing);
        assertEquals(FarmObservation.State.MAY_BE_READY, due.state);
        assertTrue(due.display(growing.estimateAt).contains("may be ready"));
        assertEquals(0, FarmObservation.read(FarmType.HERB.implementation, "32:" + NOW, NOW, false, null).estimateAt);
    }
    @Test public void patchIdentifiersAndTrackingKeysAreUniqueWithinCategory()
    {
        Set<String> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (FarmPatch patch : FarmPatch.all())
        {
            assertTrue("duplicate id " + patch.id, ids.add(patch.id));
            assertTrue("duplicate tracking key for " + patch.id, keys.add(patch.type + ":" + patch.trackingKey()));
        }
        assertTrue(FarmPatch.all().stream().anyMatch(p -> p.type == FarmType.HERB && p.point != null));
        assertTrue(FarmPatch.all().stream().anyMatch(p -> p.type == FarmType.HESPORI && p.point != null));
        assertTrue(FarmPatch.all().stream().anyMatch(p -> p.id.equals("PRIFDDINAS_FLOWER") && p.point == null));
    }
}
