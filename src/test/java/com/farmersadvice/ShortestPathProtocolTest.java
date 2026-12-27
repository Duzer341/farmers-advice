package com.farmersadvice;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShortestPathProtocolTest
{
    @Test public void queryContainsOnlySelectedTargetsAndMatchesResponse()
    {
        Set<WorldPoint> enabled = TreePatch.candidates(java.util.EnumSet.of(TreePatch.FALADOR, TreePatch.TAVERLEY), 47);
        PluginMessage query = ShortestPathProtocol.query("request-1", enabled);
        assertEquals("shortestpath", query.getNamespace());
        assertEquals("query", query.getName());
        assertEquals("request-1", query.getData().get("id"));
        assertEquals(enabled, new java.util.HashSet<>((java.util.Collection<?>) query.getData().get("target")));
        Map<String, Object> result = new HashMap<>();
        result.put("id", "request-1");
        result.put("reached", true);
        result.put("target", TreePatch.FALADOR.point);
        PluginMessage answer = new PluginMessage("shortestpath", "result", result);
        assertEquals(TreePatch.FALADOR.point, ShortestPathProtocol.selectedTarget(answer, "request-1", enabled));
        assertNull(ShortestPathProtocol.selectedTarget(answer, "old-request", enabled));
        result.put("target", TreePatch.VARROCK.point);
        assertNull(ShortestPathProtocol.selectedTarget(answer, "request-1", enabled));
        result.put("target", TreePatch.FALADOR.point);
        result.put("reached", false);
        assertNull(ShortestPathProtocol.selectedTarget(answer, "request-1", enabled));
    }

    @Test public void clearRequiresMatchingCurrentSingleTarget()
    {
        WorldPoint target = TreePatch.VARROCK.point;
        assertEquals("check", ShortestPathProtocol.getTarget("check").getData().get("id"));
        assertEquals("clear", ShortestPathProtocol.clear().getName());
        Map<String, Object> data = new HashMap<>();
        data.put("id", "check"); data.put("set", true); data.put("target", java.util.List.of(target));
        PluginMessage current = new PluginMessage("shortestpath", "currentTarget", data);
        assertTrue(ShortestPathProtocol.isCurrentTarget(current, "check", target));
        assertFalse(ShortestPathProtocol.isCurrentTarget(current, "old", target));
        data.put("target", java.util.List.of(TreePatch.FALADOR.point));
        assertFalse(ShortestPathProtocol.isCurrentTarget(current, "check", target));
        data.put("target", java.util.List.of(target, TreePatch.FALADOR.point));
        assertFalse(ShortestPathProtocol.isCurrentTarget(current, "check", target));
        data.put("set", false);
        assertFalse(ShortestPathProtocol.isCurrentTarget(current, "check", target));
    }

    @Test public void selectedRouteUsesOneWorldPoint()
    {
        PluginMessage path = ShortestPathProtocol.path(TreePatch.LUMBRIDGE.point);
        assertEquals("shortestpath", path.getNamespace());
        assertEquals("path", path.getName());
        assertEquals(TreePatch.LUMBRIDGE.point, path.getData().get("target"));
    }

    @Test public void acceptsReachableTileNearAnEnabledPatch()
    {
        WorldPoint nearbyVarrock = new WorldPoint(3230, 3461, 0);
        Map<String, Object> data = new HashMap<>();
        data.put("id", "route");
        data.put("reached", true);
        data.put("target", nearbyVarrock);
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        assertEquals(TreePatch.VARROCK.point, ShortestPathProtocol.selectedTarget(result, "route",
            Set.of(TreePatch.VARROCK.point, TreePatch.FALADOR.point)));
        assertNull(ShortestPathProtocol.selectedTarget(result, "route", Set.of(TreePatch.FALADOR.point)));
        data.put("target", new WorldPoint(3230, 3461, 1));
        assertNull(ShortestPathProtocol.selectedTarget(result, "route", Set.of(TreePatch.VARROCK.point)));
    }

    @Test public void rejectsAmbiguousFallback()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("id", "route");
        data.put("reached", true);
        data.put("target", new WorldPoint(100, 100, 0));
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        assertNull(ShortestPathProtocol.selectedTarget(result, "route",
            Set.of(new WorldPoint(99, 100, 0), new WorldPoint(101, 100, 0))));
    }

    @Test(expected = IllegalArgumentException.class) public void refusesAnEmptyQuery()
    {
        ShortestPathProtocol.query("none", java.util.Collections.emptySet());
    }

    @Test public void countsWalkingButDoesNotCountIdentifiedTeleports()
    {
        WorldPoint a = new WorldPoint(100, 100, 0), b = new WorldPoint(101, 100, 0);
        WorldPoint c = new WorldPoint(300, 300, 0), d = new WorldPoint(301, 300, 0);
        Map<String, Object> data = new HashMap<>();
        data.put("path", java.util.Arrays.asList(a, b, c, d));
        PluginMessage message = new PluginMessage("shortestpath", "result", data);
        assertEquals(-1, ShortestPathProtocol.walkingTiles(message));
        data.put("transports", java.util.Collections.singletonList(Map.of("origin", b, "destination", c)));
        assertEquals(2, ShortestPathProtocol.walkingTiles(message));
        java.util.List<WorldPoint> longWalk = new java.util.ArrayList<>();
        for (int x = 0; x <= 300; x++) longWalk.add(new WorldPoint(x, 100, 0));
        data.put("path", longWalk);
        assertEquals(300, ShortestPathProtocol.walkingTiles(message));
        data.put("path", java.util.Collections.emptyList());
        assertEquals(-1, ShortestPathProtocol.walkingTiles(message));
    }

    @Test public void explainsWhyAResultWasRejected()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("reached", false);
        data.put("reason", "INVALID");
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        assertTrue(ShortestPathProtocol.failureDescription(result, Set.of(TreePatch.FALADOR.point)).contains("INVALID"));
        data.put("reached", true);
        data.put("target", TreePatch.VARROCK.point);
        assertTrue(ShortestPathProtocol.failureDescription(result, Set.of(TreePatch.FALADOR.point)).contains("unexpected destination"));
    }
}
