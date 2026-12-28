package com.farmersadvice;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.events.PluginMessage;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Connected offline scenarios using the real plugin and panel, with a fake client and route provider. */
public class FarmingSandboxTest
{
    @Test public void nearbyPlantingAndHigherXpRouteUseRealEventHandlers() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch allotment = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + allotment.id, "true");
            game.position(allotment.point);
            game.state(allotment.trackingKey(), 3);
            game.start();
            game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            PluginMessage preview = game.last("query", "farmers-advice-preview-");
            assertTrue(((java.util.Collection<?>)preview.getData().get("target")).contains(allotment.point));
            game.respond(preview, allotment.point);
            assertTrue(game.label("homeCrop").contains("Potato seed"));
            assertTrue(game.text("Higher XP: Maple sapling"));
            assertTrue(game.label("homeDestination").contains("Farming Guild N"));
            game.click("Higher XP: Maple sapling");
            PluginMessage higher = game.last("query", "farmers-advice-higher-");
            assertTrue(((java.util.Collection<?>)higher.getData().get("target")).contains(TreePatch.FALADOR.point));
            game.respond(higher, TreePatch.FALADOR.point);
            assertEquals(TreePatch.FALADOR.point, game.last("path", null).getData().get("target"));
            assertTrue(game.text("Route to Falador Park"));
            assertTrue(game.text("bank"));
            game.state(allotment.trackingKey(), 6);
            game.container(InventoryID.INV);
            game.tick(25);
            PluginMessage next = game.last("query", "farmers-advice-preview-");
            assertTrue(((java.util.Collection<?>) next.getData().get("target")).contains(TreePatch.FALADOR.point));
            game.respond(next, TreePatch.FALADOR.point);
            assertTrue(game.label("homeCrop").contains("Maple sapling"));
            assertTrue(game.label("homeDestination").contains("Falador"));
        }
    }

    @Test public void openBankSuggestsBestNearbyStoredSeedsAndKeepsThemAfterClosing() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + patch.id, "true");
            game.position(patch.point); game.state(patch.trackingKey(), 3);
            game.start();
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            when(game.bank.isHidden()).thenReturn(false);
            game.container(InventoryID.BANK, new Item(ItemID.WATERMELON_SEED, 6),
                new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.tick(1);
            PluginMessage request = game.last("query", "farmers-advice-preview-");
            assertTrue(((java.util.Collection<?>) request.getData().get("target")).contains(patch.point));
            game.respond(request, patch.point);
            assertTrue(game.label("homeCrop").contains("Watermelon seed"));
            assertTrue(game.text("Get Watermelon seed from bank"));
            when(game.bank.isHidden()).thenReturn(true);
            game.tick(1);
            assertTrue(game.label("homeCrop").contains("Watermelon seed"));
            assertTrue(game.text("Get Watermelon seed from bank"));
            // Reopening must scan the current contents, not reuse an old watermelon snapshot.
            net.runelite.api.ItemContainer nowEmpty = mock(net.runelite.api.ItemContainer.class);
            when(nowEmpty.getItems()).thenReturn(new Item[0]);
            game.containers.put(InventoryID.BANK, nowEmpty);
            when(game.bank.isHidden()).thenReturn(false);
            game.tick(1);
            assertTrue(game.label("homeCrop").contains("Potato seed"));
        }
    }

    @Test public void nearbyAdviceKeepsStoredSeedsAfterBankClosesWithoutCarriedSeeds() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + patch.id, "true");
            game.position(patch.point); game.state(patch.trackingKey(), 3);
            game.start(); game.container(InventoryID.INV);
            when(game.bank.isHidden()).thenReturn(false);
            game.container(InventoryID.BANK, new Item(ItemID.WATERMELON_SEED, 48),
                new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 2));
            game.tick(1);
            PluginMessage request = game.last("query", "farmers-advice-preview-");
            game.respond(request, patch.point);
            assertTrue(game.label("homeCrop").contains("Watermelon seed"));
            when(game.bank.isHidden()).thenReturn(true);
            game.tick(1);
            assertTrue(game.label("homeCrop").contains("Watermelon seed"));
            assertTrue(game.text("Get Watermelon seed from bank"));
            assertTrue(game.label("homeDestination").contains("Farming Guild"));
        }
    }

    @Test public void openVaultSuggestsNearbyVaultSeedsWithoutUsingClosedBank() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + patch.id, "true");
            game.position(patch.point); game.state(patch.trackingKey(), 3);
            game.start(); game.container(InventoryID.INV);
            game.container(InventoryID.BANK, new Item(ItemID.WATERMELON_SEED, 3));
            when(game.vault.isHidden()).thenReturn(false);
            game.container(InventoryID.SEED_VAULT, new Item(ItemID.POTATO_SEED, 3));
            game.tick(1);
            PluginMessage request = game.last("query", "farmers-advice-preview-");
            game.respond(request, patch.point);
            assertTrue(game.label("homeCrop").contains("Potato seed"));
            assertTrue(game.text("Get Potato seed from seed vault"));
        }
    }

    @Test public void changingPreferenceRecalculatesTheMainAdvice() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + patch.id, "true"); game.position(patch.point); game.state(patch.trackingKey(), 3);
            game.start(); game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            game.respond(game.last("query", "farmers-advice-preview-"), patch.point);
            assertTrue(game.label("homeCrop").contains("Potato"));
            game.click("Settings"); game.click("Prefer nearby patches");
            PluginMessage higher = game.last("query", "farmers-advice-preview-");
            assertTrue(((java.util.Collection<?>)higher.getData().get("target")).contains(TreePatch.FALADOR.point));
            game.respond(higher, TreePatch.FALADOR.point);
            assertTrue(game.label("homeCrop").contains("Maple"));
            assertEquals("false", game.choices.get("preferNearby"));
        }
    }

    @Test public void routeToggleClearsMatchingRouteButLeavesChangedRouteAlone() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point);
            game.state(TreePatch.VARROCK.trackingKey(), 12);
            game.start(); game.container(InventoryID.INV, new Item(ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertTrue(game.text("Oak ready"));
            game.click("Oak ready");
            PluginMessage query = game.last("query", "farmers-advice-also-");
            game.respond(query, TreePatch.VARROCK.point);
            assertEquals(TreePatch.VARROCK.point, game.last("path", null).getData().get("target"));
            game.click("Click to stop route");
            PluginMessage check = game.last("getTarget", "farmers-advice-clear-");
            Map<String, Object> answer = new HashMap<>(); answer.put("id", check.getData().get("id"));
            answer.put("set", true); answer.put("target", Collections.singletonList(TreePatch.VARROCK.point));
            game.bus.post(new PluginMessage("shortestpath", "currentTarget", answer)); game.drain();
            assertEquals(1, game.count("clear")); assertTrue(game.text("Route stopped"));
            game.click("Oak ready"); query = game.last("query", "farmers-advice-also-");
            game.respond(query, TreePatch.VARROCK.point); game.click("Click to stop route");
            check = game.last("getTarget", "farmers-advice-clear-");
            answer.put("id", check.getData().get("id")); answer.put("target", Collections.singletonList(TreePatch.FALADOR.point));
            game.bus.post(new PluginMessage("shortestpath", "currentTarget", answer)); game.drain();
            assertEquals(1, game.count("clear")); assertTrue(game.text("displayed route has changed"));
        }
    }

    @Test public void cancellingPendingRouteIgnoresLateRepliesAndTimeoutIsVisible() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 12);
            game.start(); game.container(InventoryID.INV, new Item(ItemID.PLANTPOT_OAK_SAPLING, 1));
            game.click("Oak ready"); PluginMessage pending = game.last("query", "farmers-advice-also-");
            long pathsBefore = game.count("path");
            game.click("Click to stop route");
            game.respond(pending, TreePatch.VARROCK.point);
            assertEquals(pathsBefore, game.count("path")); assertTrue(game.text("Route request cancelled"));
            game.click("Oak ready");
            game.fireTimer(20);
            assertTrue(game.text("No response. Enable Shortest Path"));
            game.respond(game.last("query", "farmers-advice-also-"), TreePatch.VARROCK.point);
            assertEquals(pathsBefore, game.count("path"));
        }
    }

    @Test public void bankVaultInventoryTransferAndLogoutDoNotInventSupplies() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 3);
            game.defineItem(987654, false, true); game.defineItem(987655, true, false);
            game.start();
            when(game.vault.isHidden()).thenReturn(false);
            game.container(InventoryID.SEED_VAULT, new Item(ItemID.POTATO_SEED, 10));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            game.container(InventoryID.SEED_VAULT, new Item(ItemID.POTATO_SEED, 7));
            assertEquals(Integer.valueOf(7), game.storage("vault").get(ItemID.POTATO_SEED));
            assertEquals(Integer.valueOf(3), game.storage("inventory").get(ItemID.POTATO_SEED));
            when(game.vault.isHidden()).thenReturn(true); when(game.bank.isHidden()).thenReturn(false);
            game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_OAK_SAPLING, 1), new Item(987654, 1));
            assertFalse(game.storage("bank").containsKey(987654));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3), new Item(ItemID.PLANTPOT_OAK_SAPLING, 1), new Item(987655, 4));
            assertFalse(game.storage("inventory").containsKey(987655));
            game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_OAK_SAPLING, 0));
            assertFalse(game.seen("vaultSeen"));
            assertTrue(game.storage("vault").isEmpty());
            assertFalse(game.storage("bank").containsKey(ItemID.PLANTPOT_OAK_SAPLING));
            assertEquals(Integer.valueOf(1), game.storage("inventory").get(ItemID.PLANTPOT_OAK_SAPLING));
            assertTrue(game.text("Oak sapling"));
            GameStateChanged logout = new GameStateChanged(); logout.setGameState(GameState.LOGIN_SCREEN);
            when(game.client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
            game.bus.post(logout); game.drain();
            assertTrue(game.text("Open your bank"));
            assertTrue(game.storage("inventory").isEmpty()); assertTrue(game.storage("bank").isEmpty());
            assertFalse(game.seen("vaultSeen"));
        }
    }

    @Test public void switchingCharacterDiscardsThePreviousCharactersStorage() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 3);
            game.start();
            game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            assertTrue(game.seen("bankSeen"));
            when(game.config.getRSProfileKey()).thenReturn("other-character");
            game.container(InventoryID.INV, new Item(ItemID.PLANTPOT_OAK_SAPLING, 1));
            assertTrue(game.storage("bank").isEmpty()); assertFalse(game.seen("bankSeen"));
            assertFalse(game.storage("inventory").containsKey(ItemID.POTATO_SEED));
            assertEquals(Integer.valueOf(1), game.storage("inventory").get(ItemID.PLANTPOT_OAK_SAPLING));
            game.tick(25);
            assertFalse(game.text("Maple sapling"));
        }
    }

    @Test public void realSidebarCanRenderAtTwoWidthsWithoutGameClient() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            FarmPatch patch = FarmPatch.all().stream().filter(p -> p.id.equals("FARMING_GUILD_ALLOTMENT_N")).findFirst().get();
            game.choices.put("other_" + patch.id, "true"); game.position(patch.point); game.state(patch.trackingKey(), 3);
            game.start(); game.container(InventoryID.BANK, new Item(ItemID.PLANTPOT_MAPLE_SAPLING, 1));
            game.container(InventoryID.INV, new Item(ItemID.POTATO_SEED, 3));
            game.respond(game.last("query", "farmers-advice-preview-"), patch.point);
            java.nio.file.Path dir = java.nio.file.Paths.get("build", "reports", "farming-sandbox");
            java.nio.file.Files.createDirectories(dir);
            for (int width : new int[]{220, 300}) {
                java.awt.image.BufferedImage image = game.renderSidebar(width);
                assertEquals(width, image.getWidth()); assertTrue(image.getHeight() >= 600);
                javax.imageio.ImageIO.write(image, "png", dir.resolve("sidebar-" + width + ".png").toFile());
            }
        }
    }

    @Test public void growthEstimateNotifiesOnceWhenSimulatedTimePasses() throws Exception
    {
        try (FarmingSandbox game = new FarmingSandbox()) {
            game.position(TreePatch.VARROCK.point); game.state(TreePatch.VARROCK.trackingKey(), 11);
            game.start(); game.container(InventoryID.INV, new Item(ItemID.PLANTPOT_OAK_SAPLING, 1));
            verify(game.notifier, never()).notify(contains("may be ready"));
            game.clock.advance(40 * 60 + 1); game.tick(25);
            verify(game.notifier, times(1)).notify(contains("Varrock Palace Oak may be ready"));
            game.tick(25);
            verify(game.notifier, times(1)).notify(contains("Varrock Palace Oak may be ready"));
            assertTrue(game.text("Oak may be ready"));
        }
    }
}
