package com.farmersadvice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Conservative decisions for an identified patch, independent of overlay rendering. */
final class PatchCareReminder
{
    enum PatchState { UNKNOWN, EMPTY, GROWING, OTHER }
    enum CareState { UNKNOWN, NEEDED, DONE }
    enum Kind { SEED, WATER, COMPOST }

    private PatchCareReminder() { }

    /** Unknown patch identity or care state must never be presented as a confirmed action. */
    static List<Kind> decide(boolean enabled, boolean exactPatch, PatchState patch,
        boolean hasSeed, boolean hasWater, boolean hasCompost,
        boolean canWater, boolean canCompost, CareState water, CareState compost)
    {
        if (!enabled || !exactPatch || patch == PatchState.UNKNOWN || patch == PatchState.OTHER)
            return Collections.emptyList();
        List<Kind> actions = new ArrayList<>();
        if (patch == PatchState.EMPTY && hasSeed) actions.add(Kind.SEED);
        if (patch == PatchState.GROWING && canWater && hasWater && water == CareState.NEEDED)
            actions.add(Kind.WATER);
        if (canCompost && hasCompost && compost == CareState.NEEDED) actions.add(Kind.COMPOST);
        return actions;
    }
}
