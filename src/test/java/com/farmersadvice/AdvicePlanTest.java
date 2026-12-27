package com.farmersadvice;

import com.farmersadvice.tracking.FarmObservation;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class AdvicePlanTest
{
    @Test public void choosesHighestEligibleCropWithASelectedAvailablePatch()
    {
        long now = 1_700_000_000L;
        Map<Integer, Integer> bank = new HashMap<>();
        bank.put(ItemID.PLANTPOT_MAPLE_SAPLING, 4);
        bank.put(ItemID.PLANTPOT_WILLOW_SAPLING, 1);
        Map<TreePatch, TreePatchStatus> states = new EnumMap<>(TreePatch.class);
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("8:" + now, now, true));
        states.put(TreePatch.VARROCK, TreePatchStatus.read("1:" + now, now, true));
        AdvicePlan plan = AdvicePlan.choose(47, bank, EnumSet.of(TreePatch.LUMBRIDGE, TreePatch.VARROCK),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all());
        assertEquals("Maple sapling", plan.crop.name);
        assertFalse(plan.destinations.containsKey(TreePatch.LUMBRIDGE.point));
        assertEquals("Varrock Palace", plan.destinations.get(TreePatch.VARROCK.point));
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("12:" + now, now, true));
        plan = AdvicePlan.choose(47, bank, EnumSet.of(TreePatch.LUMBRIDGE, TreePatch.VARROCK),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all());
        assertFalse(plan.destinations.containsKey(TreePatch.LUMBRIDGE.point));
        assertNull(AdvicePlan.choose(47, bank, EnumSet.of(TreePatch.LUMBRIDGE),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all()));
    }

    @Test public void respectsNonTreeEnabledLocationsSeedCountsAndGrowingState()
    {
        long now = 1_700_000_000L;
        FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FALADOR_HERB")).findFirst().get();
        Set<String> selected = new HashSet<>(); selected.add(patch.id);
        Map<Integer, Integer> bank = new HashMap<>(); bank.put(ItemID.RANARR_SEED, 1);
        Map<String, FarmObservation> states = new HashMap<>();
        states.put(patch.id, FarmObservation.read(FarmType.HERB.implementation, "32:" + now, now, true, null));
        assertNull(AdvicePlan.choose(47, bank, EnumSet.noneOf(TreePatch.class), selected,
            Collections.emptyMap(), states, FarmPatch.all()));
        states.clear();
        AdvicePlan plan = AdvicePlan.choose(47, bank, EnumSet.noneOf(TreePatch.class), selected,
            Collections.emptyMap(), states, FarmPatch.all());
        assertEquals("Ranarr seed", plan.crop.name);
        assertEquals("Falador", plan.destinations.get(patch.point));
        assertNull(AdvicePlan.choose(31, bank, EnumSet.noneOf(TreePatch.class), selected,
            Collections.emptyMap(), states, FarmPatch.all()));
    }
    @Test public void doesNotRouteToGuildHerbPatchBeforeItsLevelGate()
    {
        Set<String> enabled = Collections.singleton("FARMING_GUILD_HERB");
        Map<Integer, Integer> supplies = Collections.singletonMap(ItemID.GUAM_SEED, 1);
        assertNull(AdvicePlan.choose(64, supplies, EnumSet.noneOf(TreePatch.class), enabled,
            Collections.emptyMap(), Collections.emptyMap(), FarmPatch.all()));
        AdvicePlan plan = AdvicePlan.choose(65, supplies, EnumSet.noneOf(TreePatch.class), enabled,
            Collections.emptyMap(), Collections.emptyMap(), FarmPatch.all());
        assertNotNull(plan);
        assertTrue(plan.destinations.containsValue("Farming Guild"));
    }

}
