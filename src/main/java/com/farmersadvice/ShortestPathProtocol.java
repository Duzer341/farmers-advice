package com.farmersadvice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;

final class ShortestPathProtocol
{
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
        return point instanceof WorldPoint && candidates.contains(point) ? (WorldPoint) point : null;
    }

    static PluginMessage path(WorldPoint target)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("target", target);
        return new PluginMessage("shortestpath", "path", data);
    }
}
