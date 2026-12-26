package com.farmersadvice;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

/** Tree patch locations; restricted locations are opt-in. */
enum TreePatch
{
    LUMBRIDGE("Lumbridge", 3193, 3231, 0, 1, true, 12594, VarbitID.FARMING_TRANSMIT_A),
    VARROCK("Varrock Palace", 3229, 3459, 0, 1, true, 12854, VarbitID.FARMING_TRANSMIT_A),
    FALADOR("Falador Park", 3004, 3373, 0, 1, true, 11828, VarbitID.FARMING_TRANSMIT_A),
    TAVERLEY("Taverley", 2936, 3438, 0, 1, true, 11573, VarbitID.FARMING_TRANSMIT_A),
    GNOME("Gnome Stronghold", 2436, 3415, 0, 1, true, 9781, VarbitID.FARMING_TRANSMIT_A),
    GUILD("Farming Guild (65 Farming)", 1232, 3736, 0, 65, false, 4922, VarbitID.FARMING_TRANSMIT_G),
    AUBURNVALE("Auburnvale (quest access)", 1367, 3322, 0, 1, false, 5427, VarbitID.FARMING_TRANSMIT_A);

    final String label;
    final WorldPoint point;
    final int minimumLevel;
    final boolean defaultEnabled;
    final int trackingRegion;
    final int trackingVarbit;

    TreePatch(String label, int x, int y, int plane, int minimumLevel, boolean defaultEnabled, int trackingRegion, int trackingVarbit)
    {
        this.label = label;
        this.point = new WorldPoint(x, y, plane);
        this.minimumLevel = minimumLevel;
        this.defaultEnabled = defaultEnabled;
        this.trackingRegion = trackingRegion;
        this.trackingVarbit = trackingVarbit;
    }

    String trackingKey() { return trackingRegion + "." + trackingVarbit; }

    static Set<WorldPoint> candidates(Set<TreePatch> enabled, int level)
    {
        Set<WorldPoint> result = new LinkedHashSet<>();
        for (TreePatch patch : values())
            if (enabled.contains(patch) && level >= patch.minimumLevel) result.add(patch.point);
        return result;
    }

    /** Exclude trees that are still growing or diseased, based on the last observation. */
    static Set<WorldPoint> plantingCandidates(Set<TreePatch> enabled, int level, Map<TreePatch, TreePatchStatus> states)
    {
        Set<WorldPoint> result = candidates(enabled, level);
        for (TreePatch patch : enabled)
        {
            TreePatchStatus status = states.get(patch);
            if (status != null && (status.state == TreePatchStatus.State.GROWING
                || status.state == TreePatchStatus.State.MAY_BE_READY
                || status.state == TreePatchStatus.State.DISEASED))
                result.remove(patch.point);
        }
        return result;
    }

    static TreePatch at(WorldPoint point)
    {
        for (TreePatch patch : values()) if (patch.point.equals(point)) return patch;
        return null;
    }
}
