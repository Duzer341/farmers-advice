package com.farmersadvice;

import net.runelite.api.coords.WorldPoint;

/** A last-observed crop; ready is separate from whether it is eligible for advice. */
final class TrackedPatch
{
    final String title, status;
    final WorldPoint point;
    final boolean ready, clearNearby;
    TrackedPatch(String title, String status, WorldPoint point, boolean ready)
    {
        this(title, status, point, ready, false);
    }
    TrackedPatch(String title, String status, WorldPoint point, boolean ready, boolean clearNearby)
    {
        this.title = title; this.status = status; this.point = point; this.ready = ready; this.clearNearby = clearNearby;
    }
    static boolean nearbyDead(boolean enabled, boolean dead, WorldPoint player, WorldPoint patch, int distance)
    {
        return enabled && dead && player != null && patch != null && RunOption.nearby(player, patch, distance);
    }
}
