package com.farmersadvice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;

final class ShortestPathProtocol
{
    // Shortest Path can resolve a blocked target to a walkable tile within this radius.
    private static final int MAX_FALLBACK_DISTANCE = 64;
    private ShortestPathProtocol() { }

    static PluginMessage query(String id, Set<WorldPoint> targets)
    {
        if (targets.isEmpty()) throw new IllegalArgumentException("At least one target is required");
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("target", new ArrayList<>(targets));
        return new PluginMessage("shortestpath", "query", data);
    }

    static WorldPoint selectedTarget(PluginMessage message, String id, Set<WorldPoint> candidates)
    {
        if (!"shortestpath".equals(message.getNamespace()) || !"result".equals(message.getName())
            || message.getData() == null || !id.equals(message.getData().get("id"))
            || !Boolean.TRUE.equals(message.getData().get("reached"))) return null;
        Object point = message.getData().get("target");
        return point instanceof WorldPoint ? matchingCandidate((WorldPoint) point, candidates) : null;
    }

    private static WorldPoint matchingCandidate(WorldPoint point, Set<WorldPoint> candidates)
    {
        WorldPoint match = null;
        int best = MAX_FALLBACK_DISTANCE + 1;
        for (WorldPoint candidate : candidates)
        {
            if (candidate.getPlane() != point.getPlane()) continue;
            int distance = Math.max(Math.abs(candidate.getX() - point.getX()), Math.abs(candidate.getY() - point.getY()));
            if (distance < best) { match = candidate; best = distance; }
            else if (distance == best) match = null;
        }
        return match;
    }

    static PluginMessage path(WorldPoint target)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("target", target);
        return new PluginMessage("shortestpath", "path", data);
    }

    static String failureDescription(PluginMessage message, Set<WorldPoint> candidates)
    {
        Map<String, Object> data = message.getData();
        Object reached = data.get("reached");
        Object target = data.get("target");
        Object reason = data.get("reason");
        if (!Boolean.TRUE.equals(reached))
            return "Shortest Path could not find a route (" + (reason == null ? "no reason provided" : reason) + ").";
        if (!(target instanceof WorldPoint))
            return "Shortest Path returned an invalid destination.";
        if (matchingCandidate((WorldPoint) target, candidates) == null)
            return "Shortest Path returned an unexpected destination: " + target + ".";
        return "Shortest Path returned an unexpected response.";
    }
}
