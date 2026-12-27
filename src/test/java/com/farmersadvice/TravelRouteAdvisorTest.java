package com.farmersadvice;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.events.PluginMessage;
import org.junit.Test;
import static org.junit.Assert.*;

public class TravelRouteAdvisorTest
{
    @Test public void suggestsOnlyConfirmedShortRouteWithTransport()
    {
        TravelRouteAdvisor.Site site = TravelRouteAdvisor.SITES.get(0);
        WorldPoint origin = new WorldPoint(3000, 3000, 0);
        WorldPoint arrival = new WorldPoint(site.target.getX() - 1, site.target.getY(), 0);
        Map<String, Object> data = new HashMap<>();
        data.put("id", "scan"); data.put("reached", true); data.put("target", site.target);
        data.put("path", Arrays.asList(origin, arrival, site.target));
        data.put("transports", Collections.singletonList(Map.of("origin", origin, "destination", arrival)));
        PluginMessage result = new PluginMessage("shortestpath", "result", data);
        TravelOpportunity option = TravelRouteAdvisor.fromResult("profile", site, "scan", result, 2);
        assertNotNull(option);
        assertTrue(option.patches.contains("FALADOR_HERB"));
        assertTrue(option.details.contains("settings"));
        assertNull(TravelRouteAdvisor.fromResult("profile", site, "stale", result, 2));
        assertNull(TravelRouteAdvisor.fromResult(null, site, "scan", result, 2));
        data.put("target", new WorldPoint(site.target.getX() + 6, site.target.getY(), 0));
        assertNull(TravelRouteAdvisor.fromResult("profile", site, "scan", result, 2));
        data.put("target", site.target);
        data.put("transports", Collections.emptyList());
        assertNull(TravelRouteAdvisor.fromResult("profile", site, "scan", result, 2));
        data.put("transports", Collections.singletonList(Map.of("origin", origin, "destination", arrival)));
        data.put("path", Arrays.asList(origin, arrival, site.target, new WorldPoint(site.target.getX()+1, site.target.getY(), 0)));
        assertNull(TravelRouteAdvisor.fromResult("profile", site, "scan", result, 1));
        data.put("reached", false);
        assertNull(TravelRouteAdvisor.fromResult("profile", site, "scan", result, 10));
    }
}
