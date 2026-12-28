package com.farmersadvice;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class PanelNavigationTest
{
    @Test public void oneSelectorSwitchesCategoriesAndKeepsLocationChoices() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<List<FarmPatch>> routed = new AtomicReference<>();
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), routed::set, (patch, enabled) -> { });
            FarmersAdvicePanel panel = new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { }, plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { });
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Settings")).findFirst().get().doClick();
            List<JComboBox> selectors = find(panel, JComboBox.class);
            assertEquals(1, selectors.size());
            JComboBox selector = selectors.get(0);
            assertEquals(FarmType.TREE, selector.getSelectedItem());
            selector.setSelectedItem(FarmType.HERB);
            JCheckBox first = find(plants, JCheckBox.class).stream().findFirst().get();
            String location = first.getText();
            first.doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Route to closest patch")).findFirst().get().doClick();
            assertEquals(1, routed.get().size());
            assertEquals(FarmType.HERB, routed.get().get(0).type);
            selector.setSelectedItem(FarmType.ALLOTMENT);
            selector.setSelectedItem(FarmType.HERB);
            JCheckBox restored = find(panel, JCheckBox.class).stream().filter(b -> b.getText().equals(location)).findFirst().get();
            assertTrue(restored.isSelected());
        });
    }
    @Test public void alsoCardRoutesToItsOwnPatch() throws Exception
    {
        AtomicReference<net.runelite.api.coords.WorldPoint> routed = new AtomicReference<>();
        AtomicReference<FarmersAdvicePanel> panel = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            panel.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { },
                (patch, enabled) -> { }, plants, () -> { }, routed::set, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            panel.get().updateAlso("Lumbridge: Oak ready", TreePatch.LUMBRIDGE.point);
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton card = find(panel.get(), JButton.class).stream()
                .filter(b -> b.getText().contains("Lumbridge: Oak ready")).findFirst().get();
            assertTrue(card.isEnabled());
            card.doClick();
            assertEquals(TreePatch.LUMBRIDGE.point, routed.get());
            panel.get().updateAlso("No growing or ready patches observed.", null);
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton card = find(panel.get(), JButton.class).stream()
                .filter(b -> b.getText().contains("No growing or ready patches observed.")).findFirst().get();
            assertFalse(card.isEnabled());
        });
    }
    @Test public void selectedExtraPatchesUpdatePackingAndExposeShortages() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> panel = new AtomicReference<>();
        FarmCrop crop = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Potato seed")).findFirst().get();
        RunOption first = new RunOption("a", "Falador NW", TreePatch.FALADOR.point, crop, true, false);
        RunOption second = new RunOption("b", "Falador SE", TreePatch.FALADOR.point, crop, true, false);
        java.util.Map<Integer, Integer> bank = Collections.singletonMap(crop.itemId, 4);
        java.util.Map<Integer, Integer> inventory = Collections.singletonMap(crop.itemId, 3);
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            panel.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { },
                (patch, enabled) -> { }, plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            panel.get().updateRun(TreePatch.FALADOR.point, crop, java.util.Arrays.asList(first, second), bank, inventory, true);
        });
        SwingUtilities.invokeAndWait(() -> {
            find(panel.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Falador NW")).findFirst().get().doClick();
            assertTrue(find(panel.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("withdraw 3")));
            find(panel.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Falador SE")).findFirst().get().doClick();
            assertTrue(find(panel.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("short 2")));
        });
    }
    @Test public void mixedFarmStopsProduceOnePackingList() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> panel = new AtomicReference<>();
        FarmCrop herb = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Guam seed")).findFirst().get();
        FarmCrop allotment = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Potato seed")).findFirst().get();
        FarmCrop flower = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Marigold seed")).findFirst().get();
        java.util.Map<Integer, Integer> bank = new java.util.HashMap<>();
        bank.put(herb.itemId, 1); bank.put(allotment.itemId, 6); bank.put(flower.itemId, 1);
        java.util.Set<String> enabled = new java.util.HashSet<>(java.util.Arrays.asList("FALADOR_HERB", "FALADOR_FLOWER", "FALADOR_ALLOTMENT_NW", "FALADOR_ALLOTMENT_SE"));
        FarmPatch primary = FarmPatch.all().stream().filter(p -> p.id.equals("FALADOR_HERB")).findFirst().get();
        java.util.List<RunOption> options = RunOption.find(primary.point, herb, 20, bank, EnumSet.noneOf(TreePatch.class),
            enabled, Collections.emptyMap(), Collections.emptyMap(), FarmPatch.all(), 50);
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabledPatch) -> { });
            panel.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, selected) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { }));
            panel.get().updateRun(primary.point, herb, options, bank, Collections.emptyMap(), true);
        });
        SwingUtilities.invokeAndWait(() -> {
            find(panel.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Falador NW")).findFirst().get().doClick();
            find(panel.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Falador SE")).findFirst().get().doClick();
            find(panel.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Marigold seed")).findFirst().get().doClick();
            JLabel packing = find(panel.get(), JLabel.class).stream().filter(l -> l.getText().contains("Bring for selected patches")).findFirst().get();
            assertTrue(packing.getText().contains("1 × Guam seed"));
            assertTrue(packing.getText().contains("6 × Potato seed"));
            assertTrue(packing.getText().contains("1 × Marigold seed"));
        });
    }
    @Test public void travelSuggestionsRequireClickAndRespectDisabledChoices() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        java.util.Set<String> selected = new java.util.HashSet<>();
        TravelOpportunity option = TravelOpportunity.find("profile", 50, Collections.emptyMap(),
            Collections.singletonMap(net.runelite.api.gameval.ItemID.ARDY_CAPE_MEDIUM, 1), Collections.emptyMap()).get(0);
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { },
                (patch, enabled) -> { if (enabled) selected.add(patch.id); });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { }));
            ref.get().setTravelHandler(o -> ref.get().addTravelPatches(o, id -> !id.equals("ARDOUGNE_HERB"),
                false, (patch, enabled) -> { }, plants));
            ref.get().updateTravel(Collections.singletonList(option));
            assertTrue(selected.isEmpty());
        });
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("Ardougne farm")));
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Settings")).findFirst().get().doClick();
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Recommended patches")).findFirst().get().doClick();
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("Ardougne farm")));
            assertTrue(selected.isEmpty());
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Add suggested patches")).findFirst().get().doClick();
            assertEquals(3, selected.size());
            assertFalse(selected.contains("ARDOUGNE_HERB"));
            assertTrue(selected.contains("ARDOUGNE_FLOWER"));
        });
    }
    @Test public void personalizedChoiceAddsTreesAndOtherTypesWithoutRestoringExclusions() throws Exception
    {
        Set<TreePatch> trees = EnumSet.noneOf(TreePatch.class);
        java.util.Set<String> others = new java.util.HashSet<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { },
                (patch, enabled) -> { if (enabled) others.add(patch.id); });
            FarmersAdvicePanel panel = new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { },
                (patch, enabled) -> { if (enabled) trees.add(patch); }, plants, () -> { }, ignored -> { },
                false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { });
            ArrivalPatchPlanner.Arrival arrival = new ArrivalPatchPlanner.Arrival("test", "Test", 1, 1, "");
            TravelOpportunity option = TravelOpportunity.arrival("profile", arrival,
                new java.util.HashSet<>(java.util.Arrays.asList("TREE_VARROCK", "TREE_FALADOR", "CATHERBY_HERB", "CATHERBY_FLOWER")));
            int added = panel.addTravelPatches(option, id -> !id.equals("TREE_VARROCK") && !id.equals("CATHERBY_HERB"),
                false, (patch, enabled) -> { if (enabled) trees.add(patch); }, plants);
            assertEquals(2, added);
            assertTrue(trees.contains(TreePatch.FALADOR));
            assertFalse(trees.contains(TreePatch.VARROCK));
            assertTrue(others.contains("CATHERBY_FLOWER"));
            assertFalse(others.contains("CATHERBY_HERB"));
        });
    }
    @Test public void setupCanAdjustDistanceChoosePatchesAndFinish() throws Exception
    {
        java.util.concurrent.atomic.AtomicInteger distance = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicBoolean finished = new java.util.concurrent.atomic.AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            FarmersAdvicePanel panel = new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { },
                (patch, enabled) -> { }, plants, () -> { }, ignored -> { }, true, 50,
                distance::set, 150, ignored -> { }, false, false, ignored -> { }, () -> finished.set(true));
            assertTrue(find(panel, JLabel.class).stream().anyMatch(l -> l.getText().contains("Welcome to")));
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("3. Nearby distance")).findFirst().get().doClick();
            find(panel, JSpinner.class).get(0).setValue(25);
            assertEquals(25, distance.get());
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Save and return to setup")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("2. Choose patches")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Advanced: choose patches")).findFirst().get().doClick();
            assertFalse(find(panel, JCheckBox.class).isEmpty());
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Setup & scan status")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Finish setup")).findFirst().get().doClick();
            assertTrue(finished.get());
            assertTrue(find(panel, JButton.class).stream().anyMatch(b -> b.getText().equals("Settings")));
        });
    }
    @Test public void setupOpensPersonalizedSuggestionsWithoutChangingChoices() throws Exception
    {
        java.util.Set<String> applied = new java.util.HashSet<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { },
                (patch, selected) -> { if (selected) applied.add(patch.id); });
            FarmersAdvicePanel panel = new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { },
                (patch, selected) -> { }, plants, () -> { }, ignored -> { }, true, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { });
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("2. Choose patches")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Find patches for my travel")).findFirst().get().doClick();
            assertTrue(find(panel, JButton.class).stream().anyMatch(b -> b.getText().equals("Find recommended patches")));
            assertTrue(applied.isEmpty());
        });
    }
    @Test public void setupWalkLimitAndUnlockReviewNavigationWork() throws Exception
    {
        java.util.concurrent.atomic.AtomicInteger walk = new java.util.concurrent.atomic.AtomicInteger();
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, true, 50, ignored -> { }, 150, walk::set, false, false, ignored -> { }, () -> { }));
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("2. Choose patches")).findFirst().get().doClick();
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Find patches for my travel")).findFirst().get().doClick();
            find(ref.get(), JSpinner.class).get(0).setValue(75);
            assertEquals(75, walk.get());
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Done choosing patches")).findFirst().get().doClick();
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Finish setup")).findFirst().get().doClick();
            ref.get().travelUnlockChanged();
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton review = find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Review travel updates")).findFirst().get();
            assertTrue(review.isVisible());
            review.doClick();
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().equals("Find recommended patches")));
        });
    }
    @Test public void setupShowsCompletionOnlyAfterRealActionsAndWrapsAtAvailableWidth() throws Exception
    {
        java.util.Set<String> completed = new java.util.HashSet<>();
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, true, 50, ignored -> { }, 150, ignored -> { },
                false, false, completed::add, () -> { }));
            FarmersAdvicePanel panel = ref.get();
            assertEquals(0, find(panel, JLabel.class).stream().filter(l -> "Complete".equals(l.getToolTipText())).count());
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("2. Choose patches")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Find patches for my travel")).findFirst().get().doClick();
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Done choosing patches")).findFirst().get().doClick();
            assertTrue(completed.contains("locations"));
            assertEquals(1, find(panel, JLabel.class).stream().filter(l -> "Complete".equals(l.getToolTipText())).count());
            panel.update(true, true, true, 50, 0, 0, null);
        });
        SwingUtilities.invokeAndWait(() -> assertEquals(2, find(ref.get(), JLabel.class).stream()
            .filter(l -> "Complete".equals(l.getToolTipText())).count()));
    }
    @Test public void storageStepCompletesForBankWhileInventoryRemainsIndependent() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, true, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { }));
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("1. Scan storage")).findFirst().get().doClick();
            ref.get().update(true, false, true, 50, 0, 0, null);
        });
        SwingUtilities.invokeAndWait(() -> {
            List<JLabel> labels = find(ref.get(), JLabel.class);
            assertTrue(labels.stream().anyMatch(l -> l.getText().contains("✓ Bank: scanned")));
            assertTrue(labels.stream().anyMatch(l -> l.getText().contains("○ Inventory: waiting")));
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Back to setup")).findFirst().get().doClick();
            assertEquals(1, find(ref.get(), JLabel.class).stream().filter(l -> "Complete".equals(l.getToolTipText())).count());
            ref.get().update(true, true, false, 50, 0, 0, null);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, find(ref.get(), JLabel.class).stream().filter(l -> "Complete".equals(l.getToolTipText())).count());
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("1. Scan storage")).findFirst().get().doClick();
            List<JLabel> labels = find(ref.get(), JLabel.class);
            assertTrue(labels.stream().anyMatch(l -> l.getText().contains("✓ Inventory: scanned")));
        });
    }
    @Test public void missingSuppliesAreProminentAndPatchRouteRemainsAvailable() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { }));
            ref.get().updateHome("Get Maple sapling", "0 in inventory · 4 in bank<br>Withdraw 1 before heading to the patch.",
                "Falador Park", "About 38 walking tiles.", true, true);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("SUPPLIES NEEDED")));
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("Withdraw 1")));
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().equals("Show patch route") && b.isEnabled()));
            ref.get().updateHome("Plant Maple sapling", "1 in inventory", "Falador Park", "", true, false);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().contains("Plant Maple sapling")));
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().equals("Show route") && b.isEnabled()));
        });
    }
    @Test public void recommendationRewrapsWhenSidebarWidthChanges() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { },
                false, false, ignored -> { }, () -> { }));
            ref.get().updateHome("Plant Maple sapling", "5 available", "Varrock Palace", "", true);
        });
        SwingUtilities.invokeAndWait(() -> {
            FarmersAdvicePanel panel = ref.get();
            panel.setSize(300, 800);
            panel.dispatchEvent(new java.awt.event.ComponentEvent(panel, java.awt.event.ComponentEvent.COMPONENT_RESIZED));
            assertTrue(find(panel, JLabel.class).stream().anyMatch(l -> l.getText().contains("Varrock Palace")
                && l.getText().contains("width='240'")));
        });
    }
    @Test public void trackedReadyPatchesAppearSeparatelyAndRoute() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        AtomicReference<net.runelite.api.coords.WorldPoint> routed = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, routed::set, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().updateTrackedPatches(java.util.Arrays.asList(
                new TrackedPatch("Guild N · Allotment", "Potato harvestable", TreePatch.FALADOR.point, true),
                new TrackedPatch("Guild S · Allotment", "Potato may be ready", TreePatch.LUMBRIDGE.point, true),
                new TrackedPatch("Varrock · Tree", "Maple growing; up to 2h", TreePatch.VARROCK.point, false)));
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton north = find(ref.get(), JButton.class).stream().filter(b -> b.getText().contains("Guild N") && b.getText().contains("Potato")).findFirst().get();
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().contains("Guild S") && b.getText().contains("Potato")));
            north.doClick(); assertEquals(TreePatch.FALADOR.point, routed.get());
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Current patches")).findFirst().get().doClick();
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().equals("READY TO CHECK")));
            assertTrue(find(ref.get(), JLabel.class).stream().anyMatch(l -> l.getText().equals("OTHER TRACKED CROPS")));
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().contains("Maple growing")));
            JButton current = find(ref.get(), JButton.class).stream().filter(b -> b.getText().contains("Potato harvestable") && b.getText().contains("Show route ›")).findFirst().get();
            current.doClick(); assertEquals(TreePatch.FALADOR.point, routed.get());
            assertTrue(current.getAccessibleContext().getAccessibleName().contains("Show route"));
            current.getParent().setSize(160, 500);
            current.dispatchEvent(new java.awt.event.ComponentEvent(current, java.awt.event.ComponentEvent.COMPONENT_RESIZED));
            assertTrue(current.getText().contains("width='130'"));
        });
    }

    @Test public void nearbyPreferenceAndHigherXpAlternativeAreAvailable() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        AtomicReference<Boolean> preference = new AtomicReference<>();
        java.util.concurrent.atomic.AtomicInteger routes = new java.util.concurrent.atomic.AtomicInteger();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().setNearbyPreference(true, preference::set);
            ref.get().setHigherXpHandler(routes::incrementAndGet);
            ref.get().updateHigherXp(FarmCropCatalog.best(FarmType.TREE, 47, Collections.singletonMap(net.runelite.api.gameval.ItemID.PLANTPOT_MAPLE_SAPLING, 1)));
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton higher = find(ref.get(), JButton.class).stream().filter(b -> b.getText().contains("Higher XP: Maple sapling")).findFirst().get();
            assertTrue(higher.isVisible()); higher.doClick(); assertEquals(1, routes.get());
            find(ref.get(), JButton.class).stream().filter(b -> b.getText().equals("Settings")).findFirst().get().doClick();
            JCheckBox preferenceBox = find(ref.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Prefer nearby")).findFirst().get();
            preferenceBox.doClick(); assertEquals(Boolean.FALSE, preference.get());
        });
    }

    @Test public void alsoConsiderClickTogglesRouteAndLabel() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        java.util.List<net.runelite.api.coords.WorldPoint> clicks = new java.util.ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().setAlsoToggleHandler(clicks::add);
            ref.get().updateTrackedPatches(Collections.singletonList(new TrackedPatch("Varrock · Tree", "Maple ready", TreePatch.VARROCK.point, true)));
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton item = find(ref.get(), JButton.class).stream().filter(b -> b.getText().contains("Maple ready") && b.getText().contains("Click to show route")).findFirst().get();
            item.doClick(); assertTrue(item.getText().contains("Click to stop route"));
            item.doClick(); assertTrue(item.getText().contains("Click to show route"));
            assertEquals(java.util.Arrays.asList(TreePatch.VARROCK.point, TreePatch.VARROCK.point), clicks);
        });
    }

    @Test public void nearbyDeadPatchAppearsAlongsideReadyCropsAndDisappearsAfterClearing() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        AtomicReference<net.runelite.api.coords.WorldPoint> routed = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, routed::set, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().updateTrackedPatches(java.util.Arrays.asList(
                new TrackedPatch("Farming Guild · Flower", "Limpwurt dead · seen 1m ago", TreePatch.FALADOR.point, false, true),
                new TrackedPatch("Varrock · Tree", "Maple may be ready", TreePatch.VARROCK.point, true)));
        });
        SwingUtilities.invokeAndWait(() -> {
            JButton clear = find(ref.get(), JButton.class).stream().filter(b -> b.getText().contains("Check and clear if dead")).findFirst().get();
            assertTrue(clear.getText().contains("Limpwurt dead"));
            assertTrue(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().contains("Maple may be ready")));
            clear.doClick(); assertEquals(TreePatch.FALADOR.point, routed.get());
            ref.get().updateTrackedPatches(java.util.Arrays.asList(
                new TrackedPatch("Farming Guild · Flower", "Limpwurt dead · seen 1m ago", TreePatch.FALADOR.point, false, false),
                new TrackedPatch("Varrock · Tree", "Maple may be ready", TreePatch.VARROCK.point, true)));
        });
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().contains("Check and clear if dead")));
            ref.get().updateTrackedPatches(Collections.singletonList(new TrackedPatch("Varrock · Tree", "Maple may be ready", TreePatch.VARROCK.point, true)));
        });
        SwingUtilities.invokeAndWait(() -> assertFalse(find(ref.get(), JButton.class).stream().anyMatch(b -> b.getText().contains("Check and clear if dead"))));
    }

    @Test public void highlightingTracksOnlyMissingSelectedItems() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        AtomicReference<Set<Integer>> ids = new AtomicReference<>();
        FarmCrop crop = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Potato seed")).findFirst().get();
        FarmCrop flower = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Marigold seed")).findFirst().get();
        RunOption extra = new RunOption("flower", "Falador", TreePatch.FALADOR.point, flower, true, false);
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().setHighlightHandler(ids::set);
            ref.get().updateRun(TreePatch.FALADOR.point, crop, Collections.singletonList(extra), Collections.emptyMap(), Collections.emptyMap(), true);
            ref.get().setStorageOpen(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            JCheckBox highlight = find(ref.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Highlight missing<br>supplies")).findFirst().get();
            assertTrue(highlight.isVisible());
            assertEquals("Highlight missing supplies", highlight.getAccessibleContext().getAccessibleName());
            highlight.doClick();
            assertEquals(Collections.singleton(crop.itemId), ids.get());
            find(ref.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Marigold seed")).findFirst().get().doClick();
            assertTrue(ids.get().contains(flower.itemId));
            highlight.doClick(); assertTrue(ids.get().isEmpty());
        });
    }

    @Test public void bankHighlightsRequiredAndOptionalSuppliesSeparately() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        AtomicReference<Set<Integer>> required = new AtomicReference<>(), suggested = new AtomicReference<>();
        FarmCrop crop = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Potato seed")).findFirst().get();
        java.util.Map<Integer, Integer> bank = new java.util.HashMap<>();
        bank.put(crop.itemId, 10); bank.put(net.runelite.api.gameval.ItemID.DIBBER, 1);
        bank.put(net.runelite.api.gameval.ItemID.WATERING_CAN_8, 1); bank.put(net.runelite.api.gameval.ItemID.BUCKET_COMPOST, 1);
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().setHighlightHandler(required::set); ref.get().setSuggestedHighlightHandler(suggested::set);
            ref.get().updateRun(TreePatch.FALADOR.point, crop, Collections.emptyList(), bank, Collections.emptyMap(), true);
            ref.get().setStorageOpen(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            find(ref.get(), JCheckBox.class).stream().filter(b -> b.getText().contains("Highlight missing<br>supplies")).findFirst().get().doClick();
            assertEquals(Collections.singleton(crop.itemId), required.get());
            assertEquals(Set.of(net.runelite.api.gameval.ItemID.DIBBER, net.runelite.api.gameval.ItemID.WATERING_CAN_8,
                net.runelite.api.gameval.ItemID.BUCKET_COMPOST), suggested.get());
            find(ref.get(), JCheckBox.class).stream().filter(b -> b.getText().equals("Suggest tools & compost")).findFirst().get().doClick();
            assertTrue(suggested.get().isEmpty()); assertEquals(Collections.singleton(crop.itemId), required.get());
        });
    }

    @Test public void packingShowsItemsInTheVault() throws Exception
    {
        AtomicReference<FarmersAdvicePanel> ref = new AtomicReference<>();
        FarmCrop crop = FarmCropCatalog.all().stream().filter(c -> c.name.equals("Potato seed")).findFirst().get();
        SwingUtilities.invokeAndWait(() -> {
            FarmPlannerPanel plants = new FarmPlannerPanel(Collections.emptyMap(), ignored -> { }, (patch, enabled) -> { });
            ref.set(new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { },
                plants, () -> { }, ignored -> { }, false, 50, ignored -> { }, 150, ignored -> { }, false, false, ignored -> { }, () -> { }));
            ref.get().updateRun(TreePatch.FALADOR.point, crop, Collections.emptyList(), Collections.emptyMap(),
                Collections.emptyMap(), false, Collections.singletonMap(crop.itemId, 10), true);
        });
        SwingUtilities.invokeAndWait(() -> assertTrue(find(ref.get(), JLabel.class).stream()
            .anyMatch(l -> l.getText().contains("10 in seed vault") && l.getText().contains("withdraw 3"))));
    }

    private static <T extends Component> List<T> find(Container parent, Class<T> type)
    {
        List<T> result = new ArrayList<>();
        for (Component child : parent.getComponents())
        {
            if (type.isInstance(child)) result.add(type.cast(child));
            if (child instanceof Container) result.addAll(find((Container) child, type));
        }
        return result;
    }
}
