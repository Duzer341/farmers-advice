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

    static PluginMessage queryFrom(String id, WorldPoint start, Set<WorldPoint> targets)
    {
        PluginMessage message = query(id, targets);
        message.getData().put("start", start);
        return message;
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

    /** Return walking tiles when every non-adjacent jump is identified as a transport. */
    static int walkingTiles(PluginMessage message)
    {
        Object value = message.getData() == null ? null : message.getData().get("path");
        if (!(value instanceof java.util.List)) return -1;
        java.util.List<?> path = (java.util.List<?>) value;
        if (path.isEmpty()) return -1;
        int walked = 0;
        WorldPoint previous = null;
        for (Object step : path)
        {
            if (!(step instanceof WorldPoint)) return -1;
            WorldPoint point = (WorldPoint) step;
            if (previous != null)
            {
                int distance = Math.max(Math.abs(previous.getX() - point.getX()), Math.abs(previous.getY() - point.getY()));
                if (previous.getPlane() == point.getPlane() && distance <= 1) walked += distance;
                else if (!transportMatches(message.getData().get("transports"), previous, point)) return -1;
            }
            previous = point;
        }
        return walked;
    }
    private static boolean transportMatches(Object transports, WorldPoint origin, WorldPoint destination)
    {
        if (!(transports instanceof java.util.List)) return false;
        for (Object entry : (java.util.List<?>) transports)
            if (entry instanceof Map && origin.equals(((Map<?, ?>) entry).get("origin"))
                && destination.equals(((Map<?, ?>) entry).get("destination"))) return true;
        return false;
    }

    static PluginMessage getTarget(String id)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        return new PluginMessage("shortestpath", "getTarget", data);
    }

    static PluginMessage clear()
    {
        return new PluginMessage("shortestpath", "clear", new HashMap<>());
    }

    static boolean isCurrentTarget(PluginMessage message, String id, WorldPoint target)
    {
        if (!"shortestpath".equals(message.getNamespace()) || !"currentTarget".equals(message.getName())
            || message.getData() == null || !id.equals(message.getData().get("id"))
            || !Boolean.TRUE.equals(message.getData().get("set"))) return false;
        Object targets = message.getData().get("target");
        return targets instanceof java.util.List && ((java.util.List<?>) targets).size() == 1
            && target.equals(((java.util.List<?>) targets).get(0));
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
