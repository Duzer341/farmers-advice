package com.farmersadvice;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;

public class TrackedPatchTest
{
    @Test public void nearbyDeadRequiresEnabledObservedDeadSamePlaneAndWithinLimit()
    {
        WorldPoint player = new WorldPoint(1260, 3730, 0);
        WorldPoint patch = new WorldPoint(1266, 3730, 0);
        assertTrue(TrackedPatch.nearbyDead(true, true, player, patch, 6));
        assertFalse(TrackedPatch.nearbyDead(false, true, player, patch, 6));
        assertFalse(TrackedPatch.nearbyDead(true, false, player, patch, 6));
        assertFalse(TrackedPatch.nearbyDead(true, true, player, patch, 5));
        assertFalse(TrackedPatch.nearbyDead(true, true, player, new WorldPoint(1266, 3730, 1), 6));
        assertFalse(TrackedPatch.nearbyDead(true, true, null, patch, 6));
        assertFalse(TrackedPatch.nearbyDead(true, true, player, null, 6));
    }
}
