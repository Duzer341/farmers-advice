package com.farmersadvice;

import java.util.EnumSet;
import java.util.Set;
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

    @Test public void mapsRouteResultToPatch()
    {
        assertEquals(TreePatch.FALADOR, TreePatch.at(TreePatch.FALADOR.point));
        assertNull(TreePatch.at(new WorldPoint(0, 0, 0)));
    }
}
