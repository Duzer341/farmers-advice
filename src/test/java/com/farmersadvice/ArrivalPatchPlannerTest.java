package com.farmersadvice;

import java.util.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;
import org.junit.Test;
import static org.junit.Assert.*;

public class ArrivalPatchPlannerTest
{
    @Test public void arrivalsRespectMagicSpellbookAndFairyProgress()
    {
        assertTrue(ArrivalPatchPlanner.arrivals(24, 0, false, false, false, false, 1).isEmpty());
        assertTrue(ArrivalPatchPlanner.arrivals(25, 0, false, false, false, false, 1).stream().anyMatch(a -> a.id.equals("varrock")));
        assertFalse(ArrivalPatchPlanner.arrivals(44, 0, false, false, false, false, 1).stream().anyMatch(a -> a.id.equals("camelot")));
        assertTrue(ArrivalPatchPlanner.arrivals(45, 0, false, true, false, false, 45).stream().anyMatch(a -> a.id.equals("camelot")));
        assertTrue(ArrivalPatchPlanner.arrivals(45, 2, false, true, false, false, 45).stream().anyMatch(a -> a.id.equals("cir")));
        assertFalse(ArrivalPatchPlanner.arrivals(45, 2, false, true, false, false, 45).stream().anyMatch(a -> a.id.equals("varrock")));
    }
    @Test public void looseRunesDistinguishCarriedBankAndUnknown()
    {
        Map<Integer, Integer> carried = Map.of(556, 3, 554, 1, 563, 1);
        ArrivalPatchPlanner.Arrival ready = ArrivalPatchPlanner.arrivals(25, 0, false, false, false, false, 1,
            carried, Collections.emptyMap()).get(0);
        assertTrue(ready.note.contains("in inventory"));
        ArrivalPatchPlanner.Arrival banked = ArrivalPatchPlanner.arrivals(25, 0, false, false, false, false, 1,
            Collections.singletonMap(556, 2), Map.of(556, 1, 554, 1, 563, 1)).get(0);
        assertTrue(banked.note.contains("bank"));
        ArrivalPatchPlanner.Arrival unknown = ArrivalPatchPlanner.arrivals(25, 0, false, false, false, false, 1,
            Collections.emptyMap(), Collections.emptyMap()).get(0);
        assertTrue(unknown.note.contains("staff"));
    }
    @Test public void checksIndividualPatchesAndGuildTiers()
    {
        List<ArrivalPatchPlanner.Arrival> arrivals = ArrivalPatchPlanner.arrivals(1, 0, false, true, false, false, 45);
        Set<String> at45 = new HashSet<>();
        ArrivalPatchPlanner.checks(arrivals, 45, 150, FarmPatch.all()).forEach(c -> at45.addAll(c.patches));
        assertTrue(at45.contains("FARMING_GUILD_FLOWER"));
        assertFalse(at45.contains("FARMING_GUILD_HERB"));
        assertFalse(at45.contains("TREE_GUILD"));
        Set<String> at65 = new HashSet<>();
        ArrivalPatchPlanner.checks(arrivals, 65, 150, FarmPatch.all()).forEach(c -> at65.addAll(c.patches));
        assertTrue(at65.contains("FARMING_GUILD_HERB"));
        assertTrue(at65.contains("TREE_GUILD"));
        assertFalse(at65.contains("FARMING_GUILD_FRUIT_TREE"));
        Set<String> small = new HashSet<>();
        ArrivalPatchPlanner.checks(arrivals, 65, 5, FarmPatch.all()).forEach(c -> small.addAll(c.patches));
        assertFalse(small.contains("FARMING_GUILD_FLOWER"));
    }
    @Test public void otherFairyRingsOfferDifferentPatchTypes()
    {
        List<ArrivalPatchPlanner.Arrival> rings = ArrivalPatchPlanner.arrivals(1, 0, false, true, false, false, 45);
        List<ArrivalPatchPlanner.Check> checks = ArrivalPatchPlanner.checks(rings, 45, 150, FarmPatch.all());
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("alq") && c.patches.contains("PORT_PHASMATYS_HERB")));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("cks") && c.patches.contains("CANIFIS_MUSHROOM")));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("ciq") && c.patches.contains("YANILLE_HOPS")));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("djp") && c.patches.contains("ARDOUGNE_MONASTERY_BUSH")));
    }
    @Test public void varrockAndCamelotIncludeEveryNearbyPlantType()
    {
        List<ArrivalPatchPlanner.Arrival> arrivals = ArrivalPatchPlanner.arrivals(45, 0, false, false, false, false, 45);
        List<ArrivalPatchPlanner.Check> checks = ArrivalPatchPlanner.checks(arrivals, 45, 150, FarmPatch.all());
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("varrock") && c.patches.contains("TREE_VARROCK")
            && c.target.equals(new WorldPoint(3227, 3458, 0))));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("camelot") && c.patches.contains("CATHERBY_HERB")));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("camelot") && c.patches.contains("CATHERBY_ALLOTMENT_N")));
        assertTrue(checks.stream().anyMatch(c -> c.arrival.id.equals("camelot") && c.patches.contains("CATHERBY_FLOWER")));
    }
    @Test public void requestUsesArrivalAsStart()
    {
        WorldPoint arrival = new WorldPoint(3213, 3424, 0);
        PluginMessage query = ShortestPathProtocol.queryFrom("q", arrival, Set.of(TreePatch.VARROCK.point));
        assertEquals(arrival, query.getData().get("start"));
        assertEquals("shortestpath", query.getNamespace());
        assertEquals("query", query.getName());
    }
    @Test public void acceptsOnlyTheIdentifiedGuildEntranceAsALocalDoor()
    {
        ArrivalPatchPlanner.Arrival arrival = new ArrivalPatchPlanner.Arrival("a", "A", 1248, 3722, "");
        WorldPoint goal = new WorldPoint(1248, 3723, 0);
        ArrivalPatchPlanner.Check guild = new ArrivalPatchPlanner.Check(arrival, goal, Set.of("FARMING_GUILD_FLOWER"));
        Map<String,Object> data = new HashMap<>();
        data.put("id", "gate"); data.put("reached", true); data.put("start", arrival.point); data.put("target", goal);
        data.put("path", Arrays.asList(arrival.point, goal));
        data.put("transports", Collections.singletonList(Map.of("origin", arrival.point, "destination", goal)));
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        assertEquals(ArrivalPatchPlanner.Verdict.WITHIN, ArrivalPatchPlanner.verdict(guild, "gate", result, 1));
        ArrivalPatchPlanner.Check other = new ArrivalPatchPlanner.Check(arrival, goal, Set.of("FALADOR_HERB"));
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(other, "gate", result, 1));
    }
    @Test public void acceptsOnlyVerifiedWalkFromTheRequestedArrival()
    {
        ArrivalPatchPlanner.Arrival arrival = new ArrivalPatchPlanner.Arrival("a", "A", 100, 100, "");
        WorldPoint goal = new WorldPoint(102, 100, 0), middle = new WorldPoint(101, 100, 0);
        ArrivalPatchPlanner.Check check = new ArrivalPatchPlanner.Check(arrival, goal, Set.of("TREE_VARROCK"));
        Map<String,Object> data = new HashMap<>();
        data.put("id", "one"); data.put("reached", true); data.put("start", arrival.point); data.put("target", goal);
        data.put("path", Arrays.asList(arrival.point, middle, goal)); data.put("transports", Collections.emptyList());
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        assertEquals(ArrivalPatchPlanner.Verdict.WITHIN, ArrivalPatchPlanner.verdict(check, "one", result, 2));
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "one", null, 2));
        data.remove("transports");
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "one", result, 2));
        data.put("transports", Collections.emptyList());
        assertEquals(ArrivalPatchPlanner.Verdict.TOO_FAR, ArrivalPatchPlanner.verdict(check, "one", result, 1));
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "old", result, 2));
        data.put("transports", Collections.singletonList(Map.of("origin", middle, "destination", goal)));
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "one", result, 2));
        data.put("transports", Collections.emptyList()); data.put("start", middle);
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "one", result, 2));
        data.put("start", arrival.point); data.put("target", new WorldPoint(105, 100, 0));
        assertEquals(ArrivalPatchPlanner.Verdict.UNKNOWN, ArrivalPatchPlanner.verdict(check, "one", result, 2));
    }
}
