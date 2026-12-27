package com.farmersadvice;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class TravelOpportunityTest
{
    private static Map<Integer, Integer> item(int id) { return Collections.singletonMap(id, 1); }
    private static final Map<Integer, Integer> EMPTY = Collections.emptyMap();
    private static TravelOpportunity find(String id, List<TravelOpportunity> options)
    { return options.stream().filter(o -> o.id.equals(id)).findFirst().orElse(null); }

    @Test public void cloakTiersAndSourcesAreNotConfused()
    {
        assertTrue(TravelOpportunity.find("profile", 50, EMPTY, item(ItemID.ARDY_CAPE_EASY), EMPTY).isEmpty());
        for (int id : new int[]{ItemID.ARDY_CAPE_MEDIUM, ItemID.ARDY_CAPE_HARD, ItemID.ARDY_CAPE_ELITE, ItemID.SKILLCAPE_MAX_ARDY})
        {
            TravelOpportunity bank = find("ardougne", TravelOpportunity.find("profile", 50, EMPTY, EMPTY, item(id)));
            assertNotNull(bank); assertTrue(bank.details.contains("last scan")); assertTrue(bank.details.contains("daily uses"));
            assertEquals(4, bank.patches.size()); assertTrue(bank.patches.contains("ARDOUGNE_HERB"));
            TravelOpportunity worn = find("ardougne", TravelOpportunity.find("profile", 50, item(id), EMPTY, item(id)));
            assertTrue(worn.details.contains("equipped"));
        }
        assertTrue(TravelOpportunity.find(null, 50, item(ItemID.ARDY_CAPE_MEDIUM), EMPTY, EMPTY).isEmpty());
        assertTrue(TravelOpportunity.find("profile", 50, EMPTY, EMPTY, Collections.singletonMap(ItemID.ARDY_CAPE_MEDIUM, 0)).isEmpty());
    }

    @Test public void guildRequiresAChargedNecklaceAndChecksEachTier()
    {
        assertTrue(TravelOpportunity.find("profile", 99, EMPTY, item(ItemID.JEWL_NECKLACE_OF_SKILLS), EMPTY).isEmpty());
        for (int id : new int[]{ItemID.JEWL_NECKLACE_OF_SKILLS_1, ItemID.JEWL_NECKLACE_OF_SKILLS_2,
            ItemID.JEWL_NECKLACE_OF_SKILLS_3, ItemID.JEWL_NECKLACE_OF_SKILLS_4,
            ItemID.JEWL_NECKLACE_OF_SKILLS_5, ItemID.JEWL_NECKLACE_OF_SKILLS_6})
        {
            assertNull(find("guild", TravelOpportunity.find("profile", 44, EMPTY, item(id), EMPTY)));
            TravelOpportunity low = find("guild", TravelOpportunity.find("profile", 45, EMPTY, item(id), EMPTY));
            assertNotNull(low); assertEquals(3, low.patches.size()); assertFalse(low.guildTree);
            assertFalse(low.patches.contains("FARMING_GUILD_HERB"));
            TravelOpportunity mid = find("guild", TravelOpportunity.find("profile", 65, EMPTY, item(id), EMPTY));
            assertTrue(mid.guildTree); assertTrue(mid.patches.contains("FARMING_GUILD_HERB"));
            assertFalse(mid.patches.contains("FARMING_GUILD_FRUIT_TREE"));
            TravelOpportunity high = find("guild", TravelOpportunity.find("profile", 85, EMPTY, item(id), EMPTY));
            assertTrue(high.patches.contains("FARMING_GUILD_FRUIT_TREE"));
        }
        assertFalse(find("guild", TravelOpportunity.find("p", 64, EMPTY, item(ItemID.JEWL_NECKLACE_OF_SKILLS_1), EMPTY)).guildTree);
        assertFalse(find("guild", TravelOpportunity.find("p", 84, EMPTY, item(ItemID.JEWL_NECKLACE_OF_SKILLS_1), EMPTY)).patches.contains("FARMING_GUILD_FRUIT_TREE"));
    }

    @Test public void guildPatchLevelGatesApplyIndependentlyOfSuggestion()
    {
        Map<String, FarmPatch> patches = new HashMap<>();
        for (FarmPatch patch : FarmPatch.all()) patches.put(patch.id, patch);
        assertFalse(patches.get("FARMING_GUILD_FLOWER").allowedAtLevel(44));
        assertTrue(patches.get("FARMING_GUILD_FLOWER").allowedAtLevel(45));
        assertFalse(patches.get("FARMING_GUILD_HERB").allowedAtLevel(64));
        assertTrue(patches.get("FARMING_GUILD_HERB").allowedAtLevel(65));
        assertFalse(patches.get("FARMING_GUILD_FRUIT_TREE").allowedAtLevel(84));
        assertTrue(patches.get("FARMING_GUILD_FRUIT_TREE").allowedAtLevel(85));
        assertTrue(patches.get("ARDOUGNE_HERB").allowedAtLevel(1));
    }
}
