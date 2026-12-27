package com.farmersadvice;

import com.farmersadvice.tracking.FarmObservation;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;

/** One eligible bank item and its possible patch destinations. */
final class AdvicePlan
{
    final FarmCrop crop;
    final Map<WorldPoint, String> destinations;
    private AdvicePlan(FarmCrop crop, Map<WorldPoint, String> destinations)
    {
        this.crop = crop;
        this.destinations = destinations;
    }

    static AdvicePlan choose(int level, Map<Integer, Integer> bank, Set<TreePatch> treeEnabled,
        Set<String> otherEnabled, Map<TreePatch, TreePatchStatus> treeStates,
        Map<String, FarmObservation> otherStates, List<FarmPatch> patches)
    {
        Map<FarmType, Map<WorldPoint, String>> byType = new EnumMap<>(FarmType.class);
        Map<WorldPoint, String> trees = new LinkedHashMap<>();
        Set<WorldPoint> eligibleTrees = TreePatch.plantingCandidates(treeEnabled, level, treeStates);
        for (TreePatch patch : TreePatch.values())
            if (eligibleTrees.contains(patch.point)) trees.put(patch.point, patch.label);
        byType.put(FarmType.TREE, trees);
        for (FarmPatch patch : patches)
        {
            if (patch.point == null || !otherEnabled.contains(patch.id) || !patch.allowedAtLevel(level)) continue;
            FarmObservation state = otherStates.get(patch.id);
            if (state != null && state.state != FarmObservation.State.UNKNOWN
                && state.state != FarmObservation.State.EMPTY && state.state != FarmObservation.State.WEEDS) continue;
            byType.computeIfAbsent(patch.type, ignored -> new LinkedHashMap<>()).putIfAbsent(patch.point, patch.label);
        }
        FarmCrop best = null;
        for (FarmCrop crop : FarmCropCatalog.all())
        {
            Map<WorldPoint, String> locations = byType.get(crop.type);
            if (locations != null && !locations.isEmpty() && crop.level <= level
                && bank.getOrDefault(crop.itemId, 0) >= crop.quantity
                && (best == null || crop.xpScore > best.xpScore)) best = crop;
        }
        return best == null ? null : new AdvicePlan(best, byType.get(best.type));
    }
}
