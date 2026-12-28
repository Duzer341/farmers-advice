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

    /** Prefer the nearest enabled patch last observed empty or weedy, with enough available supplies. */
    static AdvicePlan nearby(int level, Map<Integer, Integer> inventory, WorldPoint player, int limit,
        Set<TreePatch> trees, Set<String> enabled, Map<TreePatch, TreePatchStatus> treeStates,
        Map<String, FarmObservation> states, List<FarmPatch> patches)
    {
        if (player == null) return null;
        AdvicePlan best = null;
        int distance = Integer.MAX_VALUE;
        for (TreePatch patch : TreePatch.values())
        {
            TreePatchStatus state = treeStates.get(patch);
            if (!trees.contains(patch) || level < patch.minimumLevel || state == null
                || (state.state != TreePatchStatus.State.EMPTY && state.state != TreePatchStatus.State.WEEDS)) continue;
            FarmCrop crop = FarmCropCatalog.best(FarmType.TREE, level, inventory);
            int d = distance(player, patch.point, limit);
            if (crop != null && d != Integer.MAX_VALUE && (d < distance || (d == distance && best != null && crop.xpScore > best.crop.xpScore)))
            { distance = d; best = new AdvicePlan(crop, java.util.Collections.singletonMap(patch.point, patch.label)); }
        }
        for (FarmPatch patch : patches)
        {
            FarmObservation state = states.get(patch.id);
            if (!enabled.contains(patch.id) || !patch.allowedAtLevel(level) || patch.point == null || state == null
                || (state.state != FarmObservation.State.EMPTY && state.state != FarmObservation.State.WEEDS)) continue;
            FarmCrop crop = FarmCropCatalog.best(patch.type, level, inventory);
            int d = distance(player, patch.point, limit);
            if (crop != null && d != Integer.MAX_VALUE && (d < distance || (d == distance && best != null && crop.xpScore > best.crop.xpScore)))
            { distance = d; best = new AdvicePlan(crop, java.util.Collections.singletonMap(patch.point, patch.label)); }
        }
        return best;
    }

    private static int distance(WorldPoint a, WorldPoint b, int limit)
    {
        if (a.getPlane() != b.getPlane()) return Integer.MAX_VALUE;
        int d = Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
        return d <= limit ? d : Integer.MAX_VALUE;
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
