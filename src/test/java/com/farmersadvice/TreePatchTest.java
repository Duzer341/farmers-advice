package com.farmersadvice;

import java.util.EnumSet;
import java.util.Set;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class TreePatchTest
{
    @Test public void sendsOnlyEnabledAndLevelEligiblePatches()
    {
        Set<TreePatch> enabled = EnumSet.of(TreePatch.LUMBRIDGE, TreePatch.GUILD, TreePatch.TAVERLEY);
        Set<WorldPoint> level47 = TreePatch.candidates(enabled, 47);
        assertEquals(2, level47.size());
        assertTrue(level47.contains(TreePatch.LUMBRIDGE.point));
        assertFalse(level47.contains(TreePatch.VARROCK.point));
        assertFalse(level47.contains(TreePatch.GUILD.point));
        assertTrue(TreePatch.candidates(enabled, 65).contains(TreePatch.GUILD.point));
        assertTrue(TreePatch.candidates(EnumSet.noneOf(TreePatch.class), 99).isEmpty());
    }

    @Test public void plantingRoutesSkipGrowingAndDiseasedTrees()
    {
        long now = 1_700_000_000L;
        Set<TreePatch> enabled = EnumSet.of(TreePatch.LUMBRIDGE, TreePatch.VARROCK, TreePatch.FALADOR, TreePatch.TAVERLEY);
        Map<TreePatch, TreePatchStatus> states = new EnumMap<>(TreePatch.class);
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("8:" + now, now, true));
        states.put(TreePatch.VARROCK, TreePatchStatus.read("1:" + now, now, true));
        states.put(TreePatch.FALADOR, TreePatchStatus.read("73:" + now, now, true));
        Set<WorldPoint> targets = TreePatch.plantingCandidates(enabled, 47, states);
        assertFalse(targets.contains(TreePatch.LUMBRIDGE.point));
        assertFalse(targets.contains(TreePatch.FALADOR.point));
        assertTrue(targets.contains(TreePatch.VARROCK.point));
        assertTrue(targets.contains(TreePatch.TAVERLEY.point)); // unknown is not assumed occupied
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("11:" + now, now + 2400, true));
        assertFalse(TreePatch.plantingCandidates(enabled, 47, states).contains(TreePatch.LUMBRIDGE.point));
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("12:" + now, now, true));
        assertFalse(TreePatch.plantingCandidates(enabled, 47, states).contains(TreePatch.LUMBRIDGE.point));
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("13:" + now, now, true));
        assertFalse(TreePatch.plantingCandidates(enabled, 47, states).contains(TreePatch.LUMBRIDGE.point));
        states.put(TreePatch.LUMBRIDGE, TreePatchStatus.read("3:" + now, now, true));
        assertTrue(TreePatch.plantingCandidates(enabled, 47, states).contains(TreePatch.LUMBRIDGE.point));
    }

    @Test public void mapsRouteResultToPatch()
    {
        assertEquals(TreePatch.FALADOR, TreePatch.at(TreePatch.FALADOR.point));
        assertNull(TreePatch.at(new WorldPoint(0, 0, 0)));
    }
}
