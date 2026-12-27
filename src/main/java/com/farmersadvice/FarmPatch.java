package com.farmersadvice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

/** Patch identifiers and observed Time Tracking keys. Coordinates are advisory, not unlock checks. */
final class FarmPatch
{
    final String id, label;
    final FarmType type;
    final int region, varbit;
    final WorldPoint point;
    private FarmPatch(String id, String label, FarmType type, int region, int varbit, WorldPoint point)
    { this.id = id; this.label = label; this.type = type; this.region = region; this.varbit = varbit; this.point = point; }
    String trackingKey() { return region + "." + varbit; }
    boolean allowedAtLevel(int level)
    {
        if (!id.startsWith("FARMING_GUILD_")) return true;
        switch (type)
        {
            case HERB: case HESPORI: case ANIMA: return level >= 65;
            case FRUIT_TREE: case CELASTRUS: case REDWOOD: case SPIRIT_TREE: return level >= 85;
            default: return level >= 45;
        }
    }

    private static void add(List<FarmPatch> list, String id, String label, FarmType type, int region, int varbit, WorldPoint point)
    { list.add(new FarmPatch(id, label, type, region, varbit, point)); }
    static List<FarmPatch> all()
    {
        List<FarmPatch> patches = new ArrayList<>();
        add(patches, "GNOME_STRONGHOLD_FRUIT_TREE", "Gnome Stronghold", FarmType.FRUIT_TREE, 9781, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(2475, 3445, 0));
        add(patches, "TREE_GNOME_VILLAGE_FRUIT_TREE", "Tree Gnome Village", FarmType.FRUIT_TREE, 9777, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2489, 3179, 0));
        add(patches, "CATHERBY_FRUIT_TREE", "Catherby", FarmType.FRUIT_TREE, 11317, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2860, 3433, 0));
        add(patches, "BRIMHAVEN_FRUIT_TREE", "Brimhaven", FarmType.FRUIT_TREE, 11058, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2764, 3212, 0));
        add(patches, "LLETYA_FRUIT_TREE", "Lletya", FarmType.FRUIT_TREE, 9265, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2346, 3161, 0));
        add(patches, "FARMING_GUILD_FRUIT_TREE", "Farming Guild", FarmType.FRUIT_TREE, 4922, VarbitID.FARMING_TRANSMIT_K, new WorldPoint(1242, 3758, 0));
        add(patches, "KASTORI_FRUIT_TREE", "Kastori", FarmType.FRUIT_TREE, 5423, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(1349, 3056, 0));
        add(patches, "FALADOR_HERB", "Falador", FarmType.HERB, 12083, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(3058, 3311, 0));
        add(patches, "PORT_PHASMATYS_HERB", "Port Phasmatys", FarmType.HERB, 14391, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(3605, 3529, 0));
        add(patches, "CATHERBY_HERB", "Catherby", FarmType.HERB, 11062, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(2813, 3463, 0));
        add(patches, "ARDOUGNE_HERB", "Ardougne", FarmType.HERB, 10548, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(2670, 3374, 0));
        add(patches, "HOSIDIUS_HERB", "Hosidius", FarmType.HERB, 6967, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(1738, 3550, 0));
        add(patches, "TROLL_STRONGHOLD_HERB", "Troll Stronghold", FarmType.HERB, 11321, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2826, 3694, 0));
        add(patches, "HARMONY_ISLAND_HERB", "Harmony Island", FarmType.HERB, 15148, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3789, 2837, 0));
        add(patches, "WEISS_HERB", "Weiss", FarmType.HERB, 11325, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2847, 3931, 0));
        add(patches, "FARMING_GUILD_HERB", "Farming Guild", FarmType.HERB, 4922, VarbitID.FARMING_TRANSMIT_E, new WorldPoint(1238, 3726, 0));
        add(patches, "CIVITAS_HERB", "Civitas", FarmType.HERB, 6192, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(1581, 3094, 0));
        add(patches, "FALADOR_ALLOTMENT_NW", "Falador NW", FarmType.ALLOTMENT, 12083, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3055, 3308, 0));
        add(patches, "FALADOR_ALLOTMENT_SE", "Falador SE", FarmType.ALLOTMENT, 12083, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3055, 3308, 0));
        add(patches, "CATHERBY_ALLOTMENT_N", "Catherby N", FarmType.ALLOTMENT, 11062, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2810, 3464, 0));
        add(patches, "CATHERBY_ALLOTMENT_S", "Catherby S", FarmType.ALLOTMENT, 11062, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(2810, 3464, 0));
        add(patches, "ARDOUGNE_ALLOTMENT_N", "Ardougne N", FarmType.ALLOTMENT, 10548, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2667, 3375, 0));
        add(patches, "ARDOUGNE_ALLOTMENT_S", "Ardougne S", FarmType.ALLOTMENT, 10548, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(2667, 3375, 0));
        add(patches, "PORT_PHASMATYS_ALLOTMENT_NW", "Port Phasmatys NW", FarmType.ALLOTMENT, 14391, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3602, 3526, 0));
        add(patches, "PORT_PHASMATYS_ALLOTMENT_SE", "Port Phasmatys SE", FarmType.ALLOTMENT, 14391, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3602, 3526, 0));
        add(patches, "HOSIDIUS_ALLOTMENT_NE", "Hosidius NE", FarmType.ALLOTMENT, 6967, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1735, 3555, 0));
        add(patches, "HOSIDIUS_ALLOTMENT_SW", "Hosidius SW", FarmType.ALLOTMENT, 6967, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(1735, 3555, 0));
        add(patches, "FARMING_GUILD_ALLOTMENT_N", "Farming Guild N", FarmType.ALLOTMENT, 4922, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(1266, 3730, 0));
        add(patches, "FARMING_GUILD_ALLOTMENT_S", "Farming Guild S", FarmType.ALLOTMENT, 4922, VarbitID.FARMING_TRANSMIT_D, new WorldPoint(1266, 3730, 0));
        add(patches, "CIVITAS_ALLOTMENT_N", "Civitas N", FarmType.ALLOTMENT, 6192, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1586, 3099, 0));
        add(patches, "CIVITAS_ALLOTMENT_S", "Civitas S", FarmType.ALLOTMENT, 6192, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(1586, 3099, 0));
        add(patches, "PRIFDDINAS_ALLOTMENT_N", "Prifddinas N", FarmType.ALLOTMENT, 13151, VarbitID.FARMING_TRANSMIT_A, null);
        add(patches, "PRIFDDINAS_ALLOTMENT_S", "Prifddinas S", FarmType.ALLOTMENT, 13151, VarbitID.FARMING_TRANSMIT_B, null);
        add(patches, "HARMONY_ISLAND_ALLOTMENT", "Harmony Island", FarmType.ALLOTMENT, 15148, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3794, 2836, 0));
        add(patches, "FALADOR_FLOWER", "Falador", FarmType.FLOWER, 12083, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(3055, 3308, 0));
        add(patches, "CATHERBY_FLOWER", "Catherby", FarmType.FLOWER, 11062, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(2810, 3464, 0));
        add(patches, "ARDOUGNE_FLOWER", "Ardougne", FarmType.FLOWER, 10548, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(2667, 3375, 0));
        add(patches, "PORT_PHASMATYS_FLOWER", "Port Phasmatys", FarmType.FLOWER, 14391, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(3602, 3526, 0));
        add(patches, "HOSIDIUS_FLOWER", "Hosidius", FarmType.FLOWER, 6967, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(1735, 3555, 0));
        add(patches, "FARMING_GUILD_FLOWER", "Farming Guild", FarmType.FLOWER, 4922, VarbitID.FARMING_TRANSMIT_H, new WorldPoint(1266, 3730, 0));
        add(patches, "CIVITAS_FLOWER", "Civitas", FarmType.FLOWER, 6192, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(1586, 3099, 0));
        add(patches, "PRIFDDINAS_FLOWER", "Prifddinas", FarmType.FLOWER, 13151, VarbitID.FARMING_TRANSMIT_C, null);
        add(patches, "KASTORI_FLOWER", "Kastori", FarmType.FLOWER, 5423, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(1353, 3023, 0));
        add(patches, "LUMBRIDGE_HOPS", "Lumbridge", FarmType.HOPS, 12851, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3229, 3315, 0));
        add(patches, "SEERS_VILLAGE_HOPS", "Seers Village", FarmType.HOPS, 10551, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2667, 3526, 0));
        add(patches, "YANILLE_HOPS", "Yanille", FarmType.HOPS, 10288, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2576, 3105, 0));
        add(patches, "ALDARIN_HOPS", "Aldarin", FarmType.HOPS, 5421, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1365, 2939, 0));
        add(patches, "CHAMPIONS_GUILD_BUSH", "Champions Guild", FarmType.BUSH, 12596, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3181, 3357, 0));
        add(patches, "RIMMINGTON_BUSH", "Rimmington", FarmType.BUSH, 11570, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2940, 3221, 0));
        add(patches, "ETCETERIA_BUSH", "Etceteria", FarmType.BUSH, 10300, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2591, 3863, 0));
        add(patches, "ARDOUGNE_MONASTERY_BUSH", "Ardougne Monastery", FarmType.BUSH, 10290, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2617, 3225, 0));
        add(patches, "FARMING_GUILD_BUSH", "Farming Guild", FarmType.BUSH, 4922, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(1260, 3733, 0));
        add(patches, "AL_KHARID_CACTUS", "Al Kharid", FarmType.CACTUS, 13106, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3315, 3202, 0));
        add(patches, "FARMING_GUILD_CACTUS", "Farming Guild", FarmType.CACTUS, 4922, VarbitID.FARMING_TRANSMIT_F, new WorldPoint(1264, 3747, 0));
        add(patches, "CANIFIS_MUSHROOM", "Canifis", FarmType.MUSHROOM, 13622, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3451, 3472, 0));
        add(patches, "DRAYNOR_MANOR_BELLADONNA", "Draynor Manor", FarmType.BELLADONNA, 12340, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3086, 3354, 0));
        add(patches, "AUBURNVALE_BELLADONNA", "Auburnvale", FarmType.BELLADONNA, 5427, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(1450, 3354, 0));
        add(patches, "FOSSIL_ISLAND_SEAWEED_NORTH", "Fossil Island North", FarmType.SEAWEED, 15008, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3733, 10273, 1));
        add(patches, "FOSSIL_ISLAND_SEAWEED_SOUTH", "Fossil Island South", FarmType.SEAWEED, 15008, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3733, 10267, 1));
        add(patches, "FOSSIL_ISLAND_HARDWOOD_EAST", "Fossil Island East", FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3715, 3835, 0));
        add(patches, "FOSSIL_ISLAND_HARDWOOD_MIDDLE", "Fossil Island Middle", FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3708, 3833, 0));
        add(patches, "FOSSIL_ISLAND_HARDWOOD_WEST", "Fossil Island West", FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(3702, 3837, 0));
        add(patches, "LOCUS_OASIS_HARDWOOD", "Locus Oasis", FarmType.HARDWOOD_TREE, 6702, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1687, 2972, 0));
        add(patches, "ANGLERS_RETREAT_HARDWOOD", "Anglers Retreat", FarmType.HARDWOOD_TREE, 9770, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2471, 2703, 0));
        add(patches, "TAI_BWO_WANNAI_CALQUAT", "Tai Bwo Wannai", FarmType.CALQUAT, 11056, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2796, 3101, 0));
        add(patches, "KASTORI_CALQUAT", "Kastori", FarmType.CALQUAT, 5423, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1367, 3032, 0));
        add(patches, "THE_GREAT_CONCH_CALQUAT", "The Great Conch", FarmType.CALQUAT, 12581, VarbitID.FARMING_TRANSMIT_C, new WorldPoint(3128, 2405, 0));
        add(patches, "FARMING_GUILD_CELASTRUS", "Farming Guild", FarmType.CELASTRUS, 4922, VarbitID.FARMING_TRANSMIT_L, new WorldPoint(1244, 3750, 0));
        add(patches, "FARMING_GUILD_REDWOOD", "Farming Guild", FarmType.REDWOOD, 4922, VarbitID.FARMING_TRANSMIT_I, new WorldPoint(1229, 3751, 0));
        add(patches, "PORT_SARIM_SPIRIT_TREE", "Port Sarim", FarmType.SPIRIT_TREE, 12082, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3060, 3258, 0));
        add(patches, "ETCETERIA_SPIRIT_TREE", "Etceteria", FarmType.SPIRIT_TREE, 10300, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(2613, 3858, 0));
        add(patches, "BRIMHAVEN_SPIRIT_TREE", "Brimhaven", FarmType.SPIRIT_TREE, 11058, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(2802, 3203, 0));
        add(patches, "HOSIDIUS_SPIRIT_TREE", "Hosidius", FarmType.SPIRIT_TREE, 6967, VarbitID.FARMING_TRANSMIT_F, new WorldPoint(1693, 3542, 0));
        add(patches, "FARMING_GUILD_SPIRIT_TREE", "Farming Guild", FarmType.SPIRIT_TREE, 4922, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(1253, 3750, 0));
        add(patches, "PRIFDDINAS_CRYSTAL_TREE", "Prifddinas", FarmType.CRYSTAL_TREE, 13151, VarbitID.FARMING_TRANSMIT_E, new WorldPoint(3291, 6118, 0));
        // Atlas-derived route points; these require in-game verification.
        add(patches, "FARMING_GUILD_ANIMA", "Farming Guild", FarmType.ANIMA, 4922, VarbitID.FARMING_TRANSMIT_M, new WorldPoint(1232, 3723, 0));
        add(patches, "FARMING_GUILD_HESPORI", "Farming Guild", FarmType.HESPORI, 5021, VarbitID.FARMING_TRANSMIT_J, new WorldPoint(1247, 10087, 0));
        add(patches, "GREAT_CONCH_CORAL_EAST", "Great Conch East", FarmType.CORAL, 12581, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(3299, 8860, 1));
        add(patches, "GREAT_CONCH_CORAL_WEST", "Great Conch West", FarmType.CORAL, 12581, VarbitID.FARMING_TRANSMIT_B, new WorldPoint(3294, 8860, 1));
        add(patches, "ENTRANA_HOPS", "Entrana", FarmType.HOPS, 11060, VarbitID.FARMING_TRANSMIT_A, new WorldPoint(2811, 3337, 0));
        add(patches, "HOSIDIUS_GRAPES_A1", "Hosidius East 1", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_A1, new WorldPoint(1808, 3562, 0));
        add(patches, "HOSIDIUS_GRAPES_A2", "Hosidius East 2", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_A2, new WorldPoint(1808, 3560, 0));
        add(patches, "HOSIDIUS_GRAPES_B1", "Hosidius East 3", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_B1, new WorldPoint(1808, 3558, 0));
        add(patches, "HOSIDIUS_GRAPES_B2", "Hosidius East 4", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_B2, new WorldPoint(1808, 3553, 0));
        add(patches, "HOSIDIUS_GRAPES_C1", "Hosidius East 5", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_C1, new WorldPoint(1808, 3551, 0));
        add(patches, "HOSIDIUS_GRAPES_C2", "Hosidius East 6", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_C2, new WorldPoint(1808, 3549, 0));
        add(patches, "HOSIDIUS_GRAPES_D1", "Hosidius West 1", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_D1, new WorldPoint(1807, 3562, 0));
        add(patches, "HOSIDIUS_GRAPES_D2", "Hosidius West 2", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_D2, new WorldPoint(1807, 3560, 0));
        add(patches, "HOSIDIUS_GRAPES_E1", "Hosidius West 3", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_E1, new WorldPoint(1807, 3558, 0));
        add(patches, "HOSIDIUS_GRAPES_E2", "Hosidius West 4", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_E2, new WorldPoint(1807, 3553, 0));
        add(patches, "HOSIDIUS_GRAPES_F1", "Hosidius West 5", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_F1, new WorldPoint(1807, 3551, 0));
        add(patches, "HOSIDIUS_GRAPES_F2", "Hosidius West 6", FarmType.GRAPES, 7223, VarbitID.FARMING_TRANSMIT_F2, new WorldPoint(1807, 3549, 0));
        return Collections.unmodifiableList(patches);
    }
}
