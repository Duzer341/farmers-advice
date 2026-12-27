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
    @Test public void nearbyPrefersKnownEmptyPatchWithCarriedSeedsOverStoredHighXp()
    {
        long now = 1_700_000_000L;
        FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
        Map<String, FarmObservation> states = new HashMap<>();
        states.put(patch.id, FarmObservation.read(FarmType.ALLOTMENT.implementation, "3:" + now, now, true, null));
        Map<Integer, Integer> carried = Collections.singletonMap(ItemID.POTATO_SEED, 3);
        Map<Integer, Integer> all = new HashMap<>(carried); all.put(ItemID.PLANTPOT_MAPLE_SAPLING, 1);
        Set<String> enabled = Collections.singleton(patch.id);
        AdvicePlan near = AdvicePlan.nearby(47, carried, patch.point, 50, EnumSet.of(TreePatch.FALADOR), enabled,
            Collections.emptyMap(), states, FarmPatch.all());
        assertNotNull(near); assertEquals("Potato seed", near.crop.name); assertTrue(near.destinations.containsKey(patch.point));
        assertEquals("Maple sapling", AdvicePlan.choose(47, all, EnumSet.of(TreePatch.FALADOR), enabled,
            Collections.emptyMap(), states, FarmPatch.all()).crop.name);
        assertNull(AdvicePlan.nearby(47, Collections.singletonMap(ItemID.POTATO_SEED, 2), patch.point, 50,
            EnumSet.noneOf(TreePatch.class), enabled, Collections.emptyMap(), states, FarmPatch.all()));
        assertNull(AdvicePlan.nearby(47, carried, patch.point, 50, EnumSet.noneOf(TreePatch.class),
            Collections.emptySet(), Collections.emptyMap(), states, FarmPatch.all()));
        assertNull(AdvicePlan.nearby(44, carried, patch.point, 50, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), states, FarmPatch.all()));
        assertNull(AdvicePlan.nearby(47, carried, TreePatch.FALADOR.point, 50, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), states, FarmPatch.all()));
        states.clear();
        assertNull(AdvicePlan.nearby(47, carried, patch.point, 50, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), states, FarmPatch.all()));
    }

    @Test public void nearbyRejectsOccupiedAndDifferentPlaneAndSupportsTrees()
    {
        long now = 1_700_000_000L;
        Map<TreePatch, TreePatchStatus> states = new EnumMap<>(TreePatch.class);
        states.put(TreePatch.FALADOR, TreePatchStatus.read("8:" + now, now, true));
        Map<Integer, Integer> carried = Collections.singletonMap(ItemID.PLANTPOT_OAK_SAPLING, 1);
        assertNull(AdvicePlan.nearby(47, carried, TreePatch.FALADOR.point, 50, EnumSet.of(TreePatch.FALADOR),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all()));
        states.put(TreePatch.FALADOR, TreePatchStatus.read("3:" + now, now, true));
        assertNotNull(AdvicePlan.nearby(47, carried, TreePatch.FALADOR.point, 50, EnumSet.of(TreePatch.FALADOR),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all()));
        net.runelite.api.coords.WorldPoint upstairs = new net.runelite.api.coords.WorldPoint(TreePatch.FALADOR.point.getX(), TreePatch.FALADOR.point.getY(), 1);
        assertNull(AdvicePlan.nearby(47, carried, upstairs, 50, EnumSet.of(TreePatch.FALADOR),
            Collections.emptySet(), states, Collections.emptyMap(), FarmPatch.all()));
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
