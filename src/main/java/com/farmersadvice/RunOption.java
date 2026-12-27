package com.farmersadvice;

import com.farmersadvice.tracking.FarmObservation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;

/** A selectable additional patch; eligibility is based on last observed state. */
final class RunOption
{
    final String id, label;
    final WorldPoint point;
    final FarmCrop crop;
    final boolean nearby, unknown;
    RunOption(String id, String label, WorldPoint point, FarmCrop crop, boolean nearby, boolean unknown)
    { this.id = id; this.label = label; this.point = point; this.crop = crop; this.nearby = nearby; this.unknown = unknown; }

    static List<RunOption> find(WorldPoint first, FarmCrop primary, int level, Map<Integer, Integer> holdings,
        Set<TreePatch> trees, Set<String> enabled, Map<TreePatch, TreePatchStatus> treeStates,
        Map<String, FarmObservation> states, List<FarmPatch> patches, int nearbyTiles)
    {
        List<RunOption> result = new ArrayList<>();
        boolean skippedPrimary = false;
        Set<WorldPoint> eligibleTrees = TreePatch.plantingCandidates(trees, level, treeStates);
        for (TreePatch patch : TreePatch.values())
        {
            if (!eligibleTrees.contains(patch.point)) continue;
            if (!skippedPrimary && primary.type == FarmType.TREE && patch.point.equals(first)) { skippedPrimary = true; continue; }
            FarmCrop crop = FarmCropCatalog.best(FarmType.TREE, level, holdings);
            if (crop != null) result.add(new RunOption("tree:" + patch.name(), patch.label, patch.point, crop, nearby(first, patch.point, nearbyTiles), !treeStates.containsKey(patch) || treeStates.get(patch).state == TreePatchStatus.State.UNKNOWN));
        }
        for (FarmPatch patch : patches)
        {
            if (patch.point == null || !enabled.contains(patch.id) || !patch.allowedAtLevel(level)) continue;
            FarmObservation state = states.get(patch.id);
            if (state != null && state.state != FarmObservation.State.UNKNOWN && state.state != FarmObservation.State.EMPTY
                && state.state != FarmObservation.State.WEEDS) continue;
            if (!skippedPrimary && primary.type == patch.type && patch.point.equals(first)) { skippedPrimary = true; continue; }
            FarmCrop crop = FarmCropCatalog.best(patch.type, level, holdings);
            if (crop != null) result.add(new RunOption(patch.id, patch.label, patch.point, crop, nearby(first, patch.point, nearbyTiles), state == null || state.state == FarmObservation.State.UNKNOWN));
        }
        return result;
    }
    static boolean nearby(WorldPoint first, WorldPoint point, int nearbyTiles)
    {
        return first.getPlane() == point.getPlane()
            && Math.max(Math.abs(first.getX() - point.getX()), Math.abs(first.getY() - point.getY())) <= nearbyTiles;
    }
}
