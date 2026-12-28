package com.farmersadvice;

import java.util.Locale;
import java.util.Set;

/** Conservative recognition of patch types from player-visible names and inspections. */
final class PatchReminderKinds
{
    private PatchReminderKinds() { }
    static FarmType named(String text)
    {
        if (text == null) return null;
        String name = text.replaceAll("<[^>]*>", "").toLowerCase(Locale.ROOT);
        if (name.contains("allotment") || name.contains("vegetable patch")) return FarmType.ALLOTMENT;
        if (name.contains("flower patch")) return FarmType.FLOWER;
        if (name.contains("herb patch")) return FarmType.HERB;
        if (name.contains("hardwood tree patch")) return FarmType.HARDWOOD_TREE;
        if (name.contains("fruit tree patch")) return FarmType.FRUIT_TREE;
        if (name.contains("spirit tree patch")) return FarmType.SPIRIT_TREE;
        if (name.contains("crystal tree patch")) return FarmType.CRYSTAL_TREE;
        if (name.contains("redwood") && name.contains("patch")) return FarmType.REDWOOD;
        if (name.contains("celastrus") && name.contains("patch")) return FarmType.CELASTRUS;
        if (name.contains("calquat") && name.contains("patch")) return FarmType.CALQUAT;
        if (name.contains("tree patch")) return FarmType.TREE;
        if (name.contains("hops patch") || name.contains("hop patch")) return FarmType.HOPS;
        if (name.contains("bush patch")) return FarmType.BUSH;
        if (name.contains("cactus patch")) return FarmType.CACTUS;
        if (name.contains("mushroom") && name.contains("patch")) return FarmType.MUSHROOM;
        if (name.contains("belladonna") && name.contains("patch")) return FarmType.BELLADONNA;
        if (name.contains("seaweed") && name.contains("patch")) return FarmType.SEAWEED;
        if (name.contains("grapevine") && name.contains("patch")) return FarmType.GRAPES;
        if (name.contains("hespori") && name.contains("patch")) return FarmType.HESPORI;
        if (name.contains("anima") && name.contains("patch")) return FarmType.ANIMA;
        if (name.contains("coral") && name.contains("patch")) return FarmType.CORAL;
        return null;
    }
    static FarmType target(String text)
    {
        FarmType direct = named(text);
        if (direct != null || text == null) return direct;
        String name = text.replaceAll("<[^>]*>", "").toLowerCase(Locale.ROOT);
        FarmType found = null;
        for (FarmCrop crop : FarmCropCatalog.all()) {
            String stem = crop.name.toLowerCase(Locale.ROOT).replace(" sapling", "").replace(" seed", "").replace(" spore", "");
            if (stem.length() < 3 || !name.contains(stem)) continue;
            if (found != null && found != crop.type) return null;
            found = crop.type;
        }
        return found;
    }
    static boolean waterable(FarmType type)
    { return type == FarmType.ALLOTMENT || type == FarmType.FLOWER || type == FarmType.HOPS; }
    static boolean compostable(FarmType type)
    {
        switch (type) {
            case TREE: case FRUIT_TREE: case HARDWOOD_TREE: case ALLOTMENT: case FLOWER: case HERB:
            case HOPS: case BUSH: case CACTUS: case MUSHROOM: case BELLADONNA: case CALQUAT:
            case SPIRIT_TREE: case SEAWEED: case CELASTRUS: case REDWOOD: case CRYSTAL_TREE: return true;
            default: return false;
        }
    }
    /** Shared destinations cannot distinguish disabled individual beds; suppress ambiguous groups. */
    static boolean enabledAt(FarmType type, int region, int level, Set<TreePatch> trees, Set<String> enabled)
    {
        boolean found = false;
        if (type == FarmType.TREE) for (TreePatch patch : TreePatch.values()) {
            if (patch.trackingRegion != region || level < patch.minimumLevel) continue;
            found = true; if (!trees.contains(patch)) return false;
        }
        for (FarmPatch patch : FarmPatch.all()) {
            if (patch.type != type || patch.region != region || !patch.allowedAtLevel(level)) continue;
            found = true; if (!enabled.contains(patch.id)) return false;
        }
        return found;
    }
}
