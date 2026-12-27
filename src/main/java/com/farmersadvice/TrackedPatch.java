package com.farmersadvice;

import net.runelite.api.coords.WorldPoint;

/** A last-observed crop; ready is separate from whether it is eligible for advice. */
final class TrackedPatch
{
    final String title, status;
    final WorldPoint point;
    final boolean ready;
    TrackedPatch(String title, String status, WorldPoint point, boolean ready)
    {
        this.title = title; this.status = status; this.point = point; this.ready = ready;
    }
}
