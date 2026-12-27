package com.farmersadvice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;

/** Builds individual walking checks from travel arrivals, not the player's current position. */
final class ArrivalPatchPlanner
{
    static final class Arrival
    {
        final String id, label, note;
        final WorldPoint point;
        Arrival(String id, String label, int x, int y, String note)
        { this.id = id; this.label = label; this.point = new WorldPoint(x, y, 0); this.note = note; }
    }
    static final class Check
    {
        final Arrival arrival;
        final WorldPoint target;
        final Set<String> patches;
        Check(Arrival arrival, WorldPoint target, Set<String> patches)
        { this.arrival = arrival; this.target = target; this.patches = Collections.unmodifiableSet(new LinkedHashSet<>(patches)); }
    }
    enum Verdict { WITHIN, TOO_FAR, UNKNOWN }

    /** Spellbook 0 = standard. Altered Varrock destination requires the player's diary setting. */
    static List<Arrival> arrivals(int magic, int spellbook, boolean varrockGrandExchange,
        boolean fairyUnlocked, boolean cloak, boolean necklace, int farming)
    {
        return arrivals(magic, spellbook, varrockGrandExchange, fairyUnlocked, cloak, necklace, farming,
            Collections.emptyMap(), Collections.emptyMap());
    }

    static List<Arrival> arrivals(int magic, int spellbook, boolean varrockGrandExchange,
        boolean fairyUnlocked, boolean cloak, boolean necklace, int farming,
        Map<Integer, Integer> inventory, Map<Integer, Integer> bank)
    {
        List<Arrival> result = new ArrayList<>();
        if (spellbook == 0)
        {
            if (magic >= 25)
            {
                result.add(new Arrival("varrock", "Varrock teleport", 3213, 3424, spellNote(inventory, bank, 3, 554, 1) + " Check destination."));
                if (varrockGrandExchange) result.add(new Arrival("varrock_ge", "Varrock teleport: Grand Exchange", 3165, 3479, spellNote(inventory, bank, 3, 554, 1) + " Select the Grand Exchange destination."));
            }
            if (magic >= 31) result.add(new Arrival("lumbridge", "Lumbridge teleport", 3221, 3218, spellNote(inventory, bank, 3, 557, 1)));
            if (magic >= 37) result.add(new Arrival("falador", "Falador teleport", 2964, 3378, spellNote(inventory, bank, 3, 555, 1)));
            if (magic >= 45) result.add(new Arrival("camelot", "Camelot teleport", 2757, 3479, spellNote(inventory, bank, 5, 0, 0) + " Seers destination not included yet."));
        }
        if (fairyUnlocked)
        {
            String ringNote = "Check starting ring, staff or diary, and local access.";
            result.add(new Arrival("cir", "Fairy ring CIR", 1302, 3762, ringNote + " Kourend access required."));
            result.add(new Arrival("alq", "Fairy ring ALQ", 3597, 3495, ringNote));
            result.add(new Arrival("cks", "Fairy ring CKS", 3447, 3470, ringNote));
            result.add(new Arrival("akr", "Fairy ring AKR", 1826, 3540, ringNote + " Kourend access required."));
            result.add(new Arrival("ckr", "Fairy ring CKR", 2801, 3003, ringNote));
            result.add(new Arrival("djp", "Fairy ring DJP", 2658, 3230, ringNote));
            result.add(new Arrival("ciq", "Fairy ring CIQ", 2528, 3127, ringNote));
            result.add(new Arrival("als", "Fairy ring ALS", 2644, 3495, ringNote));
        }
        if (cloak) result.add(new Arrival("ardougne", "Ardougne cloak farm teleport", 2665, 3374,
            "Check cloak location and remaining uses."));
        if (necklace && farming >= 45) result.add(new Arrival("guild", "Skills necklace: Farming Guild", 1248, 3725,
            "Check necklace location and charges."));
        return result;
    }

    /** Recognizes loose basic runes; staffs, combinations and pouches deliberately remain unknown. */
    private static String spellNote(Map<Integer, Integer> inventory, Map<Integer, Integer> bank,
        int air, int element, int elementCount)
    {
        if (hasRunes(inventory, Collections.emptyMap(), air, element, elementCount)) return "Required loose runes in inventory.";
        if (hasRunes(inventory, bank, air, element, elementCount)) return "Runes last seen in bank: withdraw missing runes.";
        return "Check runes, staff and rune pouch.";
    }
    private static boolean hasRunes(Map<Integer, Integer> inventory, Map<Integer, Integer> bank,
        int air, int element, int elementCount)
    {
        return (long) inventory.getOrDefault(556, 0) + bank.getOrDefault(556, 0) >= air
            && (long) inventory.getOrDefault(563, 0) + bank.getOrDefault(563, 0) >= 1
            && (elementCount == 0 || (long) inventory.getOrDefault(element, 0) + bank.getOrDefault(element, 0) >= elementCount);
    }

    static List<Check> checks(List<Arrival> arrivals, int farming, int maxWalk, List<FarmPatch> patches)
    {
        Map<WorldPoint, Set<String>> points = new LinkedHashMap<>();
        for (TreePatch tree : TreePatch.values())
        {
            // The Varrock target is a blocked patch footprint. This nearby walkable approach
            // was checked against Shortest Path collision data; live interaction needs verification.
            WorldPoint approach = tree == TreePatch.VARROCK ? new WorldPoint(3227, 3458, 0) : tree.point;
            if (farming >= tree.minimumLevel) points.computeIfAbsent(approach, ignored -> new LinkedHashSet<>()).add("TREE_" + tree.name());
        }
        for (FarmPatch patch : patches)
            if (patch.point != null && patch.allowedAtLevel(farming))
                points.computeIfAbsent(patch.point, ignored -> new LinkedHashSet<>()).add(patch.id);
        List<Check> checks = new ArrayList<>();
        for (Arrival arrival : arrivals)
            for (Map.Entry<WorldPoint, Set<String>> entry : points.entrySet())
            {
                WorldPoint target = entry.getKey();
                int lowerBound = Math.max(Math.abs(target.getX() - arrival.point.getX()), Math.abs(target.getY() - arrival.point.getY()));
                // A same-plane walk cannot beat this bound. Other planes require a transition and stay unknown.
                if (target.getPlane() == arrival.point.getPlane() && (maxWalk == 0 || lowerBound <= maxWalk))
                    checks.add(new Check(arrival, target, entry.getValue()));
            }
        return checks;
    }

    static String patchNames(Set<String> ids)
    {
        List<String> names = new ArrayList<>();
        for (TreePatch tree : TreePatch.values()) if (ids.contains("TREE_" + tree.name())) names.add(tree.label + " tree");
        for (FarmPatch patch : FarmPatch.all()) if (ids.contains(patch.id)) names.add(patch.label + " " + patch.type.toString().toLowerCase(java.util.Locale.ROOT));
        return String.join(", ", names);
    }

    static Verdict verdict(Check check, String id, PluginMessage result, int maxWalk)
    {
        if (result == null || result.getData() == null || !check.arrival.point.equals(result.getData().get("start"))
            || ShortestPathProtocol.selectedTarget(result, id, Collections.singleton(check.target)) == null) return Verdict.UNKNOWN;
        Object resolved = result.getData().get("target");
        WorldPoint end = (WorldPoint) resolved;
        if (end.getPlane() != check.target.getPlane()
            || Math.max(Math.abs(end.getX() - check.target.getX()), Math.abs(end.getY() - check.target.getY())) > 1) return Verdict.UNKNOWN;
        Object pathValue = result.getData().get("path");
        if (!(pathValue instanceof List) || ((List<?>) pathValue).isEmpty()) return Verdict.UNKNOWN;
        List<?> path = (List<?>) pathValue;
        if (!check.arrival.point.equals(path.get(0)) || !end.equals(path.get(path.size() - 1))) return Verdict.UNKNOWN;
        Object transports = result.getData().get("transports");
        if (!(transports instanceof List)) return Verdict.UNKNOWN;
        // Query cannot override settings, so never mistake a second teleport for walking.
        // The specifically mapped Farming Guild entrance is a one-tile door, not a teleport.
        for (Object transport : (List<?>) transports)
            if (!isGuildEntrance(check, transport)) return Verdict.UNKNOWN;
        int walked = ShortestPathProtocol.walkingTiles(result);
        if (walked < 0) return Verdict.UNKNOWN;
        return maxWalk > 0 && walked > maxWalk ? Verdict.TOO_FAR : Verdict.WITHIN;
    }
    private static boolean isGuildEntrance(Check check, Object entry)
    {
        if (!(entry instanceof Map) || check.patches.stream().noneMatch(id -> id.startsWith("FARMING_GUILD_") || id.equals("TREE_GUILD"))) return false;
        Object from = ((Map<?, ?>) entry).get("origin"), to = ((Map<?, ?>) entry).get("destination");
        if (!(from instanceof WorldPoint) || !(to instanceof WorldPoint)) return false;
        WorldPoint a = (WorldPoint) from, b = (WorldPoint) to;
        return a.getPlane() == 0 && b.getPlane() == 0 && (a.getX() == 1248 || a.getX() == 1249)
            && b.getX() == a.getX() && ((a.getY() == 3722 && b.getY() == 3723)
                || (a.getY() == 3723 && b.getY() == 3722));
    }
    private ArrivalPatchPlanner() { }
}
