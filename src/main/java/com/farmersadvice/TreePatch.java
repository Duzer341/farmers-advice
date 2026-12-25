package com.farmersadvice;

import java.util.LinkedHashSet;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;

/** Tree patch locations; restricted locations are opt-in. */
enum TreePatch
{
    LUMBRIDGE("Lumbridge", 3193, 3231, 0, 1, true),
    VARROCK("Varrock Palace", 3229, 3459, 0, 1, true),
    FALADOR("Falador Park", 3004, 3373, 0, 1, true),
    TAVERLEY("Taverley", 2936, 3438, 0, 1, true),
    GNOME("Gnome Stronghold", 2436, 3415, 0, 1, true),
    GUILD("Farming Guild (65 Farming)", 1232, 3736, 0, 65, false),
    AUBURNVALE("Auburnvale (quest access)", 1367, 3322, 0, 1, false);

    final String label;
    final WorldPoint point;
    final int minimumLevel;
    final boolean defaultEnabled;

    TreePatch(String label, int x, int y, int plane, int minimumLevel, boolean defaultEnabled)
    {
        this.label = label;
        this.point = new WorldPoint(x, y, plane);
        this.minimumLevel = minimumLevel;
        this.defaultEnabled = defaultEnabled;
    }

    static Set<WorldPoint> candidates(Set<TreePatch> enabled, int level)
    {
        Set<WorldPoint> result = new LinkedHashSet<>();
        for (TreePatch patch : values())
            if (enabled.contains(patch) && level >= patch.minimumLevel) result.add(patch.point);
        return result;
    }

    static TreePatch at(WorldPoint point)
    {
        for (TreePatch patch : values()) if (patch.point.equals(point)) return patch;
        return null;
    }
}
