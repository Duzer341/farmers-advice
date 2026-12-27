package com.farmersadvice;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;

/** Farm clusters to check using Shortest Path, rather than duplicating its travel rules. */
final class TravelRouteAdvisor
{
    static final class Site
    {
        final String id, name;
        final WorldPoint target;
        final Set<String> patches;
        Site(String id, String name, WorldPoint target, String... patches)
        {
            this.id = id; this.name = name; this.target = target;
            this.patches = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(patches)));
        }
    }
    static final List<Site> SITES = Collections.unmodifiableList(Arrays.asList(
        new Site("falador", "Falador farm", new WorldPoint(3055, 3308, 0), "FALADOR_HERB", "FALADOR_FLOWER", "FALADOR_ALLOTMENT_NW", "FALADOR_ALLOTMENT_SE"),
        new Site("catherby", "Catherby farm", new WorldPoint(2810, 3464, 0), "CATHERBY_HERB", "CATHERBY_FLOWER", "CATHERBY_ALLOTMENT_N", "CATHERBY_ALLOTMENT_S"),
        new Site("ardougne", "Ardougne farm", new WorldPoint(2667, 3375, 0), "ARDOUGNE_HERB", "ARDOUGNE_FLOWER", "ARDOUGNE_ALLOTMENT_N", "ARDOUGNE_ALLOTMENT_S"),
        new Site("morytania", "Morytania farm", new WorldPoint(3602, 3526, 0), "PORT_PHASMATYS_HERB", "PORT_PHASMATYS_FLOWER", "PORT_PHASMATYS_ALLOTMENT_NW", "PORT_PHASMATYS_ALLOTMENT_SE"),
        new Site("hosidius", "Hosidius farm", new WorldPoint(1735, 3555, 0), "HOSIDIUS_HERB", "HOSIDIUS_FLOWER", "HOSIDIUS_ALLOTMENT_NE", "HOSIDIUS_ALLOTMENT_SW")));

    static TravelOpportunity fromResult(String profile, Site site, String request, PluginMessage result, int maxWalk)
    {
        if (profile == null || ShortestPathProtocol.selectedTarget(result, request, Collections.singleton(site.target)) == null) return null;
        Object resolved = result.getData().get("target");
        WorldPoint destination = (WorldPoint) resolved; // selectedTarget checked its type
        if (destination.getPlane() != site.target.getPlane()
            || Math.max(Math.abs(destination.getX() - site.target.getX()), Math.abs(destination.getY() - site.target.getY())) > 5) return null;
        int walked = ShortestPathProtocol.walkingTiles(result);
        if (walked < 0 || (maxWalk > 0 && walked > maxWalk)) return null;
        Object transports = result.getData().get("transports");
        if (!(transports instanceof List) || ((List<?>) transports).isEmpty()) return null;
        StringBuilder methods = new StringBuilder();
        for (Object entry : (List<?>) transports)
        {
            if (!(entry instanceof java.util.Map)) continue;
            Object description = ((java.util.Map<?, ?>) entry).get("displayInfo");
            if (!(description instanceof String)) continue;
            String safe = ((String) description).replaceAll("<[^>]*>", " ").replaceAll("[^a-zA-Z0-9 ,:()'/-]", " ").trim();
            if (safe.isEmpty()) continue;
            if (safe.length() > 70) safe = safe.substring(0, 70);
            if (methods.length() > 0) methods.append("; ");
            methods.append(safe);
            if (methods.length() >= 100) break;
        }
        return TravelOpportunity.route(profile, site.id, site.name, site.patches, walked, methods.toString());
    }
    private TravelRouteAdvisor() { }
}
