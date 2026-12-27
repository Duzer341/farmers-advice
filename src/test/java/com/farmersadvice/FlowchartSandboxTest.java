package com.farmersadvice;

import java.util.Collections;
import java.util.List;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.events.PluginMessage;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** End-to-end setup decisions. Routes in these tests are synthetic, not collision-map checks. */
public class FlowchartSandboxTest
{
    @Test public void varrockScanRespectsExplicitExclusions() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.choices.put("patch_VARROCK", "false");
            game.position(TreePatch.VARROCK.point); game.start(); game.openTravelScan();
            List<PluginMessage> requests = game.completeTravelScan(q -> "walk");
            assertFalse(requests.isEmpty());
            TravelOpportunity varrock = game.travelOptions().stream().filter(o -> o.id.equals("arrival_varrock")).findFirst().get();
            assertTrue(varrock.patches.contains("TREE_VARROCK"));
            assertTrue(varrock.details.contains("Check runes"));
            assertTrue(varrock.patches.contains("CHAMPIONS_GUILD_BUSH"));
            game.click("Add all suggested patches");
            assertEquals("false", game.choices.get("patch_VARROCK"));
            assertEquals("true", game.choices.get("other_CHAMPIONS_GUILD_BUSH"));
        }
    }

    @Test public void camelotFindsDifferentCropTypesAndUserCanAddThem() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(45);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "walk");
            TravelOpportunity camelot = game.travelOptions().stream().filter(o -> o.id.equals("arrival_camelot")).findFirst().get();
            assertTrue(camelot.patches.contains("CATHERBY_HERB"));
            assertTrue(camelot.patches.contains("CATHERBY_FLOWER"));
            assertTrue(camelot.patches.contains("CATHERBY_ALLOTMENT_N"));
            game.click("Add all suggested patches");
            assertEquals("true", game.choices.get("other_CATHERBY_HERB"));
            assertEquals("true", game.choices.get("other_CATHERBY_FLOWER"));
            assertEquals("true", game.choices.get("other_CATHERBY_ALLOTMENT_N"));
        }
    }

    @Test public void fairyRingGuildRespectsLevelAndDistanceLimits() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(1);
            when(game.client.getVarbitValue(VarbitID.FAIRY2_QUEENCURE_QUEST)).thenReturn(40);
            game.choices.put("maxWalkTiles", "150"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "walk");
            TravelOpportunity cir = game.travelOptions().stream().filter(o -> o.id.equals("arrival_cir")).findFirst().get();
            assertTrue(cir.patches.contains("FARMING_GUILD_ALLOTMENT_N"));
            assertTrue(cir.patches.contains("FARMING_GUILD_FLOWER"));
            assertFalse(cir.patches.contains("FARMING_GUILD_HERB"));
            assertFalse(cir.patches.contains("TREE_GUILD"));
            assertTrue(cir.details.contains("Check starting ring"));
        }
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(1);
            when(game.client.getVarbitValue(VarbitID.FAIRY2_QUEENCURE_QUEST)).thenReturn(40);
            game.choices.put("maxWalkTiles", "5"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "walk");
            assertFalse(game.travelOptions().stream().anyMatch(o -> o.id.equals("arrival_cir")
                && o.patches.contains("FARMING_GUILD_ALLOTMENT_N")));
        }
    }

    @Test public void unknownRoutesAreReportedWithoutMakingChanges() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "unknown");
            assertTrue(game.travelOptions().isEmpty());
            assertTrue(game.label("travelScanStatus").contains("Could not verify"));
            assertNull(game.choices.get("other_CATHERBY_HERB"));
        }
    }

    @Test public void tooLongWalkIsNotPresentedAsVerifiedOrUnknown() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "detour");
            assertTrue(game.travelOptions().isEmpty());
            assertTrue(game.label("travelScanStatus").contains("No verified nearby walks"));
            assertFalse(game.label("travelScanStatus").contains("Could not verify"));
        }
    }

    @Test public void mixedUnverifiedAndVerifiedTargetsAreKeptSeparate() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan();
            net.runelite.api.coords.WorldPoint varrockApproach = new net.runelite.api.coords.WorldPoint(3227, 3458, 0);
            game.completeTravelScan(q -> ((java.util.Collection<?>) q.getData().get("target")).contains(varrockApproach) ? "unknown" : "walk");
            assertTrue(game.label("travelScanStatus").contains("Could not verify"));
            assertTrue(game.travelOptions().stream().noneMatch(o -> o.patches.contains("TREE_VARROCK")));
            assertFalse(game.travelOptions().isEmpty());
            game.click("Find recommended patches"); game.completeTravelScan(q -> "walk");
            assertTrue(game.travelOptions().stream().anyMatch(o -> o.patches.contains("TREE_VARROCK")));
        }
    }

    @Test public void noKnownTravelMethodsDoesNotInventOptions() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(24);
            game.position(TreePatch.VARROCK.point); game.start(); game.openTravelScan();
            assertTrue(game.travelOptions().isEmpty());
            assertTrue(game.label("travelScanStatus").contains("No verified nearby walks"));
        }
    }

    @Test public void fairyRingUnlockAndGuildThresholdsAreIndependent() throws Exception
    {
        for (int level : new int[]{44, 45, 64, 65, 84, 85}) {
            try (FarmingSandbox game = new FarmingSandbox()) {
                when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(1);
                when(game.client.getRealSkillLevel(Skill.FARMING)).thenReturn(level);
                when(game.client.getVarbitValue(VarbitID.FAIRY2_QUEENCURE_QUEST)).thenReturn(40);
                game.choices.put("maxWalkTiles", "150"); game.position(TreePatch.VARROCK.point);
                game.start(); game.openTravelScan(); game.completeTravelScan(q -> "walk");
                java.util.Optional<TravelOpportunity> cir = game.travelOptions().stream().filter(o -> o.id.equals("arrival_cir")).findFirst();
                if (level < 45) assertFalse(cir.isPresent());
                else {
                    assertTrue(cir.isPresent());
                    assertTrue(cir.get().patches.contains("FARMING_GUILD_FLOWER"));
                    assertEquals(level >= 65, cir.get().patches.contains("FARMING_GUILD_HERB"));
                    assertEquals(level >= 65, cir.get().patches.contains("TREE_GUILD"));
                    assertEquals(level >= 85, cir.get().patches.contains("FARMING_GUILD_FRUIT_TREE"));
                }
            }
        }
    }

    @Test public void fairyRingRequiresTheObservedUnlock() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(1);
            when(game.client.getVarbitValue(VarbitID.FAIRY2_QUEENCURE_QUEST)).thenReturn(39);
            game.choices.put("maxWalkTiles", "150"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan(); game.completeTravelScan(q -> "walk");
            assertFalse(game.travelOptions().stream().anyMatch(o -> o.id.equals("arrival_cir")));
        }
    }

    @Test public void travelTimeoutDoesNotApplyOrAcceptLateResult() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan();
            PluginMessage pending = game.last("query", "farmers-advice-travel-");
            game.fireTimer(20);
            assertTrue(game.label("travelScanStatus").contains("No response"));
            assertTrue(game.travelOptions().isEmpty());
            game.respond(pending, TreePatch.VARROCK.point);
            assertTrue(game.travelOptions().isEmpty());
            assertNull(game.choices.get("other_CATHERBY_HERB"));
            game.click("Find recommended patches"); game.completeTravelScan(q -> "walk");
            assertTrue(game.travelOptions().stream().anyMatch(o -> o.id.equals("arrival_varrock")));
        }
    }

    @Test public void changingWalkLimitCancelsInFlightScanAndIgnoresOldResult() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan();
            PluginMessage pending = game.last("query", "farmers-advice-travel-");
            game.setVisibleSpinner(25);
            assertEquals("25", game.choices.get("maxWalkTiles"));
            assertTrue(game.label("travelScanStatus").contains("Walking limit changed"));
            game.respond(pending, TreePatch.VARROCK.point);
            assertTrue(game.travelOptions().isEmpty());
            game.click("Find recommended patches"); game.completeTravelScan(q -> "walk");
            assertTrue(game.travelOptions().stream().noneMatch(o -> o.patches.contains("TREE_VARROCK")));
        }
    }

    @Test public void switchingCharactersDuringScanCannotApplyOldResults() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan();
            PluginMessage pending = game.last("query", "farmers-advice-travel-");
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            game.tick(1); game.respond(pending, TreePatch.VARROCK.point);
            assertTrue(game.travelOptions().isEmpty());
            assertNull(game.choices.get("other_CATHERBY_HERB"));
        }
    }

    @Test public void nearbyDeadTreeAppearsThenDisappearsAfterClearing() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 137);
            game.start(); game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertTrue(game.text("Check and clear if dead"));
            game.state(TreePatch.VARROCK.trackingKey(), 3); game.tick(25);
            assertFalse(game.text("Check and clear if dead"));
            PluginMessage preview = game.last("query", "farmers-advice-preview-");
            game.respond(preview, TreePatch.VARROCK.point);
            assertTrue(game.label("homeCrop").contains("Oak sapling"));
            assertTrue(game.label("homeDestination").contains("Varrock"));
        }
    }

    @Test public void switchingCharactersImmediatelyClearsPreviousPatchObservations() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 137);
            game.start(); game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertTrue(game.text("Check and clear if dead"));
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertFalse("Old character's dead patch must not be shown for the new character", game.text("Check and clear if dead"));
        }
    }

    @Test public void routeReplyFromPreviousCharacterCannotStartAPath() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 12);
            game.start(); game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            game.click("Oak ready");
            PluginMessage old = game.last("query", "farmers-advice-also-");
            long paths = game.count("path");
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            game.container(net.runelite.api.gameval.InventoryID.INV);
            game.respond(old, TreePatch.VARROCK.point);
            assertEquals(paths, game.count("path"));
            assertFalse(game.text("Oak ready"));
        }
    }

    @Test public void missingProfileClearsOldDataAndWaitsForTheNewCharacter() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 137);
            game.start(); game.container(net.runelite.api.gameval.InventoryID.BANK,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertTrue(game.seen("bankSeen")); assertTrue(game.text("Check and clear if dead"));
            assertTrue(game.label("setupBankStatus").contains("✓"));
            when(game.config.getRSProfileKey()).thenReturn((String) null); game.tick(1);
            assertTrue(game.storage("bank").isEmpty()); assertFalse(game.seen("bankSeen"));
            assertFalse(game.seen("inventorySeen")); assertFalse(game.text("Check and clear if dead"));
            assertFalse(game.label("setupBankStatus").contains("✓"));
            assertTrue(game.label("homeCrop").contains("Waiting for character"));
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            game.container(net.runelite.api.gameval.InventoryID.INV,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertFalse(game.seen("bankSeen")); assertTrue(game.seen("inventorySeen"));
            assertTrue(game.storage("bank").isEmpty());
        }
    }

    @Test public void bankOpenedBeforeProfileIsKnownIsScannedAfterProfileResolves() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.config.getRSProfileKey()).thenReturn((String) null);
            when(game.bank.isHidden()).thenReturn(false);
            game.position(TreePatch.VARROCK.point); game.start();
            game.container(net.runelite.api.gameval.InventoryID.BANK,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            assertFalse(game.seen("bankSeen"));
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            // The inventory event may resolve the profile before the next game tick.
            game.container(net.runelite.api.gameval.InventoryID.INV);
            game.tick(1);
            assertTrue("Open bank should be scanned once the character is known", game.seen("bankSeen"));
            assertEquals(Integer.valueOf(1), game.storage("bank").get(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING));
        }
    }

    @Test public void bankOpenedBeforeProfileIsKnownIsScannedWhenTickResolvesProfile() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.config.getRSProfileKey()).thenReturn((String) null); when(game.bank.isHidden()).thenReturn(false);
            game.position(TreePatch.VARROCK.point); game.start();
            game.container(net.runelite.api.gameval.InventoryID.BANK,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            assertFalse(game.seen("bankSeen"));
            when(game.config.getRSProfileKey()).thenReturn("other-character"); game.tick(1);
            assertTrue(game.seen("bankSeen"));
            assertEquals(Integer.valueOf(1), game.storage("bank").get(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING));
        }
    }

    @Test public void openVaultIsRescannedWhenCharacterProfileResolves() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.config.getRSProfileKey()).thenReturn((String) null); when(game.vault.isHidden()).thenReturn(false);
            game.position(TreePatch.VARROCK.point); game.start();
            game.container(net.runelite.api.gameval.InventoryID.SEED_VAULT,
                new net.runelite.api.Item(net.runelite.api.gameval.ItemID.POTATO_SEED, 10));
            assertFalse(game.seen("vaultSeen"));
            when(game.config.getRSProfileKey()).thenReturn("other-character"); game.tick(1);
            assertTrue(game.seen("vaultSeen"));
            assertEquals(Integer.valueOf(10), game.storage("vault").get(net.runelite.api.gameval.ItemID.POTATO_SEED));
        }
    }

    @Test public void seasonalWorldDoesNotGenerateEstimatedGrowthAlert() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getWorldType()).thenReturn(java.util.EnumSet.of(net.runelite.api.WorldType.SEASONAL));
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 11);
            game.start(); game.clock.advance(60 * 60); game.tick(25);
            verify(game.notifier, never()).notify(contains("may be ready"));
        }
    }

    @Test public void interruptedPathfinderScanLeavesNoPartialRecommendations() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.position(TreePatch.VARROCK.point);
            game.start(); game.openTravelScan();
            PluginMessage pending = game.last("query", "farmers-advice-travel-");
            java.util.Map<String, Object> reply = new java.util.HashMap<>();
            reply.put("id", pending.getData().get("id")); reply.put("reason", "BACKEND_FAILURE");
            game.bus.post(new PluginMessage("shortestpath", "result", reply)); game.drain();
            assertTrue(game.label("travelScanStatus").contains("interrupted"));
            assertTrue(game.travelOptions().isEmpty());
        }
    }

    @Test public void newTravelUnlockPromptsReviewAndKeepsExistingSelections() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(25);
            game.choices.put("maxWalkTiles", "100"); game.choices.put("other_CATHERBY_FLOWER", "false");
            game.position(TreePatch.VARROCK.point); game.start(); game.tick(1);
            game.openTravelScan(); game.completeTravelScan(q -> "walk");
            assertFalse(game.travelOptions().stream().anyMatch(o -> o.id.equals("arrival_camelot")));
            when(game.client.getRealSkillLevel(Skill.MAGIC)).thenReturn(45);
            game.tick(1);
            assertTrue(game.label("travelScanStatus").contains("changed"));
            assertTrue(game.travelOptions().isEmpty());
            assertEquals("false", game.choices.get("other_CATHERBY_FLOWER"));
            game.click("Find recommended patches"); game.completeTravelScan(q -> "walk");
            assertTrue(game.travelOptions().stream().anyMatch(o -> o.id.equals("arrival_camelot")));
            game.click("Add all suggested patches");
            assertEquals("false", game.choices.get("other_CATHERBY_FLOWER"));
        }
    }
}
