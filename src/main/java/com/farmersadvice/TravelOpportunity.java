package com.farmersadvice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

/** Suggestions from observed item forms, not proof that a teleport can be used now. */
final class TravelOpportunity
{
    final String id, profile, title, details;
    final Set<String> patches;
    final boolean guildTree;

    private TravelOpportunity(String id, String profile, String title, String details, Set<String> patches, boolean guildTree)
    {
        this.id = id; this.profile = profile; this.title = title; this.details = details;
        this.patches = Collections.unmodifiableSet(new HashSet<>(patches)); this.guildTree = guildTree;
    }

    static TravelOpportunity route(String profile, String id, String title, Set<String> patches, int walked, String methods)
    {
        return new TravelOpportunity("route_" + id, profile, title,
            "Shortest Path: " + (methods.isEmpty() ? "travel route" : methods) + ". " + walked
                + " walking tiles. Based on its settings; check items and unlocks before going.",
            patches, false);
    }

    private static String findSource(Map<Integer, Integer> worn, Map<Integer, Integer> carried,
        Map<Integer, Integer> bank, int... ids)
    {
        for (int id : ids) if (worn.getOrDefault(id, 0) > 0) return "equipped";
        for (int id : ids) if (carried.getOrDefault(id, 0) > 0) return "in inventory";
        for (int id : ids) if (bank.getOrDefault(id, 0) > 0) return "in bank (last scan; withdraw first)";
        return null;
    }

    static List<TravelOpportunity> find(String profile, int farming, Map<Integer, Integer> worn,
        Map<Integer, Integer> carried, Map<Integer, Integer> bank)
    {
        if (profile == null) return Collections.emptyList();
        List<TravelOpportunity> opportunities = new ArrayList<>();
        String cloak = findSource(worn, carried, bank, ItemID.ARDY_CAPE_MEDIUM, ItemID.ARDY_CAPE_HARD,
            ItemID.ARDY_CAPE_ELITE, ItemID.SKILLCAPE_MAX_ARDY);
        if (cloak != null)
            opportunities.add(new TravelOpportunity("ardougne", profile, "Ardougne farm",
                "Ardougne cloak 2+ " + cloak + ". Farm teleport: check daily uses. Configure Shortest Path.",
                new HashSet<>(Arrays.asList("ARDOUGNE_HERB", "ARDOUGNE_FLOWER", "ARDOUGNE_ALLOTMENT_N", "ARDOUGNE_ALLOTMENT_S")), false));
        String necklace = findSource(worn, carried, bank, ItemID.JEWL_NECKLACE_OF_SKILLS_1, ItemID.JEWL_NECKLACE_OF_SKILLS_2,
            ItemID.JEWL_NECKLACE_OF_SKILLS_3, ItemID.JEWL_NECKLACE_OF_SKILLS_4,
            ItemID.JEWL_NECKLACE_OF_SKILLS_5, ItemID.JEWL_NECKLACE_OF_SKILLS_6);
        if (necklace != null && farming >= 45)
        {
            Set<String> patches = new HashSet<>(Arrays.asList("FARMING_GUILD_ALLOTMENT_N", "FARMING_GUILD_ALLOTMENT_S", "FARMING_GUILD_FLOWER"));
            if (farming >= 65) patches.add("FARMING_GUILD_HERB");
            if (farming >= 85) patches.add("FARMING_GUILD_FRUIT_TREE");
            String tier = farming >= 85 ? "Allotments, flower, herb, tree and fruit tree." : farming >= 65
                ? "Allotments, flower, herb and tree." : "Allotments and flower; herb and tree at 65 Farming.";
            opportunities.add(new TravelOpportunity("guild", profile, "Farming Guild", "Charged skills necklace " + necklace
                + ". " + tier + " Check access and configure Shortest Path.", patches, farming >= 65));
        }
        return opportunities;
    }
}
