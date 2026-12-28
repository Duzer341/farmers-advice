package com.farmersadvice;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import net.runelite.client.ui.PluginPanel;
import net.runelite.api.coords.WorldPoint;

final class FarmersAdvicePanel extends PluginPanel
{
    private final JLabel setupStorageCheck = new JLabel();
    private final JLabel setupLocationsCheck = new JLabel();
    private final JLabel setupTravelCheck = new JLabel();
    private final JLabel setupInventoryStatus = AdviceUi.detail("○ Inventory: waiting to scan");
    private final JLabel setupBankStatus = AdviceUi.detail("○ Bank: open your bank to scan");
    private final JLabel setupVaultStatus = AdviceUi.detail("○ Seed vault: open to scan");
    private int nearbyTiles = 50;
    private int lastWrapWidth = -1;
    private final JLabel homeRecommendationHeading = AdviceUi.heading("RECOMMENDED");
    private final JLabel homeCrop = AdviceUi.heading("Open your bank");
    private final JLabel homeReason = AdviceUi.detail("Best available XP estimate");
    private final JLabel homeDetails = AdviceUi.detail("Open your bank to get advice.");
    private final JLabel homeDestination = AdviceUi.detail(" ");
    private final JLabel homeMessage = AdviceUi.detail(" ");
    private final JPanel travelRows = AdviceUi.column();
    private final JLabel personalHeading = AdviceUi.heading("RECOMMENDED PATCHES");
    private final JPanel runSection = AdviceUi.column();
    private final JButton travelUpdate = AdviceUi.action("Review travel updates");
    private Consumer<TravelOpportunity> addOpportunity = ignored -> { };
    private final Map<String, JLabel> travelFeedback = new HashMap<>();
    private String travelKey = null;
    private List<TravelOpportunity> currentTravelOptions = java.util.Collections.emptyList();
    private final JButton applyTravelSuggestions = AdviceUi.action("Add all suggested patches");
    private final JLabel travelScanStatus = AdviceUi.detail("Scan again when travel unlocks change.");
    private Runnable travelScan = () -> { };
    private final JPanel runRows = AdviceUi.column();
    private final JLabel packing = AdviceUi.detail(" ");
    private final JPanel currentRows = AdviceUi.column();
    private final JCheckBox highlightSupplies = new JCheckBox("<html>Highlight missing<br>supplies</html>");
    private boolean storageIsOpen;
    private String trackedKey;
    private Consumer<Set<Integer>> highlightHandler = ignored -> { };
    private Consumer<Set<Integer>> suggestedHighlightHandler = ignored -> { };
    private final JCheckBox suggestExtras = new JCheckBox("Suggest tools & compost", true);
    private Consumer<Boolean> suggestExtrasHandler = ignored -> { };
    private final JLabel highlightLegend = AdviceUi.detail("Orange: planting items · Blue: suggested supplies");
    private final JPanel moreReadyRows = AdviceUi.column();
    private final JButton higherXp = AdviceUi.action("");
    private final JLabel higherXpStatus = AdviceUi.detail(" ");
    private final JCheckBox preferNearby = new JCheckBox("Prefer nearby patches");
    private Consumer<Boolean> preferenceHandler = ignored -> { };
    private final JCheckBox patchReminder = new JCheckBox("Flower patch icons (test)");
    private Consumer<Boolean> patchReminderHandler = ignored -> { };
    private Runnable higherXpRoute = () -> { };
    private final JPanel alsoCard = AdviceUi.card();
    private final JLabel readyRouteStatus = AdviceUi.detail(" ");
    private final JLabel currentRouteStatus = AdviceUi.detail(" ");
    private final Map<String, JButton> travelButtons = new HashMap<>();
    private final JLabel runRouteStatus = AdviceUi.detail(" ");
    private final JComboBox<String> runView = new JComboBox<>(new String[]{"Near this stop", "All enabled patches"});
    private final Set<String> runSelected = new HashSet<>();
    private List<RunOption> runOptions = java.util.Collections.emptyList();
    private FarmCrop runPrimary;
    private Map<Integer, Integer> runBank = java.util.Collections.emptyMap(), runInventory = java.util.Collections.emptyMap();
    private boolean runBankSeen, runVaultSeen;
    private Map<Integer, Integer> runVault = java.util.Collections.emptyMap();
    private WorldPoint runFirst, selectedRunRoute;
    private Consumer<WorldPoint> runRoute;
    private final JButton homeGrowing = AdviceUi.action("No growing or ready patches observed.");
    private final JLabel alsoStatus = AdviceUi.detail(" ");
    private WorldPoint alsoPoint;
    private WorldPoint selectedAlso, selectedCurrentRoute;
    private Consumer<WorldPoint> toggleAlsoRoute;
    private final Map<WorldPoint, JButton> alsoButtons = new HashMap<>();
    private final JButton homeRoute = AdviceUi.action("Show route");
    private final JLabel status = AdviceUi.detail("Open your bank to scan.");
    private final JLabel advice = AdviceUi.heading("No bank scan yet");
    private final JLabel xp = AdviceUi.detail("Open your bank to see suggestions.");
    private final JLabel routeStatus = AdviceUi.detail("Choose accessible locations below.");
    private final Map<TreePatch, JCheckBox> boxes = new EnumMap<>(TreePatch.class);
    private final Map<TreePatch, JLabel> patchStates = new EnumMap<>(TreePatch.class);

    FarmersAdvicePanel(Set<TreePatch> enabled, Consumer<Set<TreePatch>> route,
        BiConsumer<TreePatch, Boolean> onChange, FarmPlannerPanel otherPlants, Runnable showAdviceRoute, Consumer<WorldPoint> showAlsoRoute,
        boolean firstSetup, int initialNearbyTiles, IntConsumer changeNearby, int initialMaxWalk, IntConsumer changeMaxWalk, boolean locationsDone, boolean travelDone,
        Consumer<String> finishStep, Runnable finishSetup)
    {
        runRoute = showAlsoRoute;
        toggleAlsoRoute = showAlsoRoute;
        nearbyTiles = initialNearbyTiles;
        setLayout(new BorderLayout());
        JPanel content = AdviceUi.column();
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 8));
        JPanel suggestion = AdviceUi.card();
        suggestion.add(AdviceUi.heading("AVAILABLE ITEMS"));
        AdviceUi.gap(suggestion, 5);
        suggestion.add(advice); suggestion.add(xp); suggestion.add(status);
        AdviceUi.fullWidth(suggestion); content.add(suggestion);
        AdviceUi.gap(content, 10);
        JButton find = AdviceUi.action("Find next tree patch");
        find.addActionListener(e -> {
            Set<TreePatch> selected = EnumSet.noneOf(TreePatch.class);
            boxes.forEach((patch, box) -> { if (box.isSelected()) selected.add(patch); });
            route.accept(selected);
        });
        content.add(find); AdviceUi.gap(content, 3); content.add(routeStatus);
        AdviceUi.gap(content, 10);
        content.add(AdviceUi.heading("TREE PATCHES"));
        content.add(AdviceUi.detail("Tick accessible patches. Occupied tree patches are skipped."));
        AdviceUi.gap(content, 5);
        for (TreePatch patch : TreePatch.values())
        {
            JCheckBox box = new JCheckBox(patch.label, enabled.contains(patch));
            box.addActionListener(e -> onChange.accept(patch, box.isSelected()));
            boxes.put(patch, box);
            JLabel patchState = AdviceUi.detail("Unknown — visit patch");
            patchStates.put(patch, patchState);
            content.add(AdviceUi.patchRow(box, patchState));
            AdviceUi.gap(content, 3);
        }
        AdviceUi.gap(content, 5);
        content.add(AdviceUi.detail("Times are estimates; disease can delay growth."));
        JPanel wrapper = AdviceUi.column();
        wrapper.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        wrapper.add(AdviceUi.heading("PATCH TYPE"));
        wrapper.add(AdviceUi.detail("Choose each plant type and tick locations you can access."));
        AdviceUi.gap(wrapper, 4);
        JComboBox<FarmType> category = new JComboBox<>(FarmType.values());
        AdviceUi.fullWidth(category);
        wrapper.add(category);
        AdviceUi.gap(wrapper, 4);
        JPanel selected = new JPanel(new BorderLayout());
        selected.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        selected.add(content, BorderLayout.NORTH);
        category.addActionListener(e -> {
            FarmType type = (FarmType) category.getSelectedItem();
            selected.removeAll();
            if (type == FarmType.TREE) selected.add(content, BorderLayout.NORTH);
            else {
                otherPlants.selectType(type);
                selected.add(otherPlants, BorderLayout.NORTH);
            }
            selected.revalidate();
            selected.repaint();
        });
        wrapper.add(selected);
        JPanel home = AdviceUi.column();
        home.setBorder(BorderFactory.createEmptyBorder(8, 7, 12, 7));
        Font bodyFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        homeReason.setFont(bodyFont);
        homeDetails.setFont(bodyFont);
        homeDestination.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        homeDestination.setForeground(Color.WHITE);
        homeMessage.setFont(bodyFont);
        homeGrowing.setFont(bodyFont);
        homeGrowing.setHorizontalAlignment(JButton.LEFT);
        homeGrowing.setBackground(new Color(45, 45, 45));
        homeGrowing.setForeground(Color.WHITE);
        homeGrowing.setEnabled(false);
        homeGrowing.addActionListener(e -> {
            if (alsoPoint == null) return;
            clickAlso(alsoPoint);
        });
        JButton settings = new JButton("Settings");
        JButton back = AdviceUi.action("Back to advice");
        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.setBackground(new Color(32, 32, 32));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(217, 138, 33)),
            BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        header.add(AdviceUi.heading("Farmer's Advice"), BorderLayout.CENTER);
        header.add(settings, BorderLayout.EAST);
        header.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        home.add(header);
        JButton currentPatches = AdviceUi.action("Current patches");
        home.add(currentPatches);
        AdviceUi.gap(home, 12);
        homeRecommendationHeading.setForeground(new Color(221, 171, 93));
        home.add(homeRecommendationHeading);
        AdviceUi.gap(home, 8);
        JPanel card = AdviceUi.card();
        card.setBorder(BorderFactory.createEmptyBorder(10, 9, 10, 9));
        homeCrop.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        card.add(homeDestination);
        AdviceUi.gap(card, 5);
        card.add(homeCrop);
        AdviceUi.gap(card, 4);
        homeReason.setVisible(false);
        card.add(homeReason);
        AdviceUi.gap(card, 4);
        card.add(homeDetails);
        AdviceUi.gap(card, 7);
        card.add(packing);
        highlightSupplies.setOpaque(true);
        highlightSupplies.setBackground(new Color(76, 62, 42));
        highlightSupplies.setForeground(Color.WHITE);
        highlightSupplies.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        highlightSupplies.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(177, 139, 72)),
            BorderFactory.createEmptyBorder(7, 7, 7, 7)));
        highlightSupplies.setBorderPainted(true);
        AdviceUi.fullWidth(highlightSupplies);
        highlightSupplies.getAccessibleContext().setAccessibleName("Highlight missing supplies");
        highlightSupplies.setToolTipText("Highlight the missing items in the open bank or seed vault");
        highlightSupplies.setVisible(false);
        highlightSupplies.addActionListener(e -> updatePacking());
        card.add(highlightSupplies);
        suggestExtras.setOpaque(false); suggestExtras.setForeground(Color.WHITE);
        suggestExtras.setToolTipText("Check which tools you need; tool leprechaun storage and some unlocks are not checked.");
        suggestExtras.addActionListener(e -> { suggestExtrasHandler.accept(suggestExtras.isSelected()); updatePacking(); });
        suggestExtras.setVisible(false); card.add(suggestExtras);
        highlightLegend.setVisible(false); card.add(highlightLegend);

        AdviceUi.fullWidth(card);
        home.add(card);
        AdviceUi.gap(home, 8);
        homeRoute.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        homeRoute.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        homeRoute.setPreferredSize(new Dimension(homeRoute.getPreferredSize().width, 32));
        homeRoute.setBackground(new Color(92, 74, 48));
        homeRoute.setForeground(Color.WHITE);
        homeRoute.setEnabled(false);
        homeRoute.addActionListener(e -> { selectedAlso = null; updateAlsoSelection(); showAdviceRoute.run(); });
        home.add(homeRoute);
        home.add(homeMessage);
        travelUpdate.setVisible(false);
        home.add(travelUpdate);
        AdviceUi.gap(home, 10);
        JLabel runHeading = AdviceUi.heading("PLAN YOUR RUN");
        runHeading.setForeground(new Color(221, 171, 93));
        runSection.add(runHeading);
        runSection.add(AdviceUi.detail("Choose extra patches to include."));
        AdviceUi.fullWidth(runView);
        runView.addActionListener(e -> rebuildRunRows());
        runSection.add(runView);
        runSection.add(runRows);

        runSection.add(runRouteStatus);
        AdviceUi.gap(runSection, 14);
        runSection.setVisible(false);
        AdviceUi.fullWidth(runSection);
        home.add(runSection);
        JLabel also = AdviceUi.heading("ALSO TO CONSIDER");
        also.setForeground(new Color(221, 171, 93));
        home.add(also);
        AdviceUi.gap(home, 7);
        alsoCard.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        alsoCard.add(homeGrowing);
        alsoCard.add(alsoStatus);
        AdviceUi.fullWidth(alsoCard);
        home.add(alsoCard);
        higherXp.setVisible(false);
        higherXp.setHorizontalAlignment(JButton.LEFT);
        higherXp.addActionListener(e -> { higherXpStatus.setText(homeHtml("Finding route…")); higherXpRoute.run(); });
        home.add(higherXp); home.add(higherXpStatus);
        home.add(moreReadyRows);
        home.add(readyRouteStatus);
        AdviceUi.gap(home, 12);
        JPanel outer = new JPanel(new BorderLayout());
        JPanel settingsPage = AdviceUi.column();
        JPanel setupPage = AdviceUi.column();
        JPanel storagePage = AdviceUi.column();
        JPanel locationsPage = AdviceUi.column();
        JPanel distancePage = AdviceUi.column();
        JPanel travelPage = AdviceUi.column();
        JPanel currentPage = AdviceUi.column();
        currentPage.setBorder(BorderFactory.createEmptyBorder(10, 8, 12, 8));
        JButton currentBack = AdviceUi.action("Back to advice");
        currentPage.add(currentBack);
        currentPage.add(AdviceUi.heading("CURRENT PATCHES"));
        currentPage.add(responsiveText(currentPage, "Last observed crops. Select a patch to show its route. Times are estimates."));
        currentPage.add(currentRouteStatus);
        currentPage.add(currentRows);
        for (JPanel page : new JPanel[]{setupPage, storagePage, locationsPage, distancePage, travelPage})
            page.setBorder(BorderFactory.createEmptyBorder(10, 8, 12, 8));

        JPanel welcome = AdviceUi.card();
        welcome.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(217, 138, 33)),
            BorderFactory.createEmptyBorder(10, 8, 10, 8)));
        JLabel greeting = AdviceUi.heading(homeHtml("Welcome to<br>Farmer's Advice"));
        greeting.setForeground(new Color(221, 171, 93));
        greeting.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        welcome.add(greeting);
        AdviceUi.fullWidth(welcome);
        setupPage.add(welcome);
        AdviceUi.gap(setupPage, 10);
        setupPage.add(responsiveText(setupPage, "Choose a step to get started. You can change your choices later."));
        AdviceUi.gap(setupPage, 8);
        JButton storageStep = AdviceUi.action("1. Scan storage");
        JButton locationsStep = AdviceUi.action("2. Choose patches");
        JButton distanceStep = AdviceUi.action("3. Nearby distance");
        JButton done = AdviceUi.action("Finish setup");
        JButton skip = AdviceUi.action("Remind me next time");
        setStepStatus(setupStorageCheck, false);
        setStepStatus(setupLocationsCheck, locationsDone);
        setStepStatus(setupTravelCheck, travelDone);
        setupPage.add(setupStep(storageStep, setupStorageCheck)); AdviceUi.gap(setupPage, 5);
        setupPage.add(setupStep(locationsStep, setupLocationsCheck)); AdviceUi.gap(setupPage, 5);
        setupPage.add(setupStep(distanceStep, setupTravelCheck)); AdviceUi.gap(setupPage, 10);
        setupPage.add(done); setupPage.add(skip);

        storagePage.add(AdviceUi.heading("1. SCAN STORAGE"));
        AdviceUi.gap(storagePage, 8);
        storagePage.add(setupInventoryStatus);
        storagePage.add(setupBankStatus);
        storagePage.add(setupVaultStatus);
        AdviceUi.gap(storagePage, 6);
        storagePage.add(responsiveText(storagePage, "Open your bank in game to scan it. Inventory updates while you play."));
        AdviceUi.gap(storagePage, 6);
        storagePage.add(responsiveText(storagePage, "Open the seed vault to scan its contents. Counts are session-only and may become stale."));
        storagePage.add(responsiveText(storagePage, "Patch status: enable Time Tracking and visit each patch."));
        JButton storageBack = AdviceUi.action("Back to setup");
        storagePage.add(storageBack);

        locationsPage.add(AdviceUi.heading("2. CHOOSE PATCHES"));
        AdviceUi.gap(locationsPage, 8);
        locationsPage.add(responsiveText(locationsPage, "Build recommendations using your travel and walking limit, or choose patches yourself."));
        AdviceUi.gap(locationsPage, 8);
        JButton setupTravelSuggestions = AdviceUi.action("Find patches for my travel");
        JButton advanced = AdviceUi.action("Advanced: choose patches");
        JButton locationsBack = AdviceUi.action("Back to setup");
        locationsPage.add(setupTravelSuggestions);
        AdviceUi.gap(locationsPage, 6);
        locationsPage.add(advanced); AdviceUi.gap(locationsPage, 6); locationsPage.add(locationsBack);

        distancePage.add(AdviceUi.heading("3. NEARBY DISTANCE"));
        distancePage.add(responsiveText(distancePage, "Maximum map tiles between patches. Walking distance can be longer."));
        JSpinner distance = new JSpinner(new SpinnerNumberModel(initialNearbyTiles, 1, 250, 5));
        AdviceUi.fullWidth(distance);
        distance.addChangeListener(e -> {
            nearbyTiles = (Integer) distance.getValue();
            changeNearby.accept(nearbyTiles);
            rebuildRunRows();
        });
        distancePage.add(distance);
        AdviceUi.gap(distancePage, 8);
        distancePage.add(AdviceUi.heading("MAX WALK FROM ARRIVAL"));
        distancePage.add(responsiveText(distancePage, "Maximum walking tiles from a teleport or fairy ring to a patch. Set 0 for no limit."));
        JSpinner maxWalk = new JSpinner(new SpinnerNumberModel(initialMaxWalk, 0, 1000, 25));
        AdviceUi.fullWidth(maxWalk);
        maxWalk.addChangeListener(e -> changeMaxWalk.accept((Integer) maxWalk.getValue()));
        distancePage.add(maxWalk);
        JButton distanceBack = AdviceUi.action("Save and return to setup");
        distancePage.add(distanceBack);

        JButton travelBackTop = AdviceUi.action("Back");
        travelPage.add(travelBackTop);
        personalHeading.setForeground(new Color(221, 171, 93));
        travelPage.add(personalHeading);
        AdviceUi.gap(travelPage, 6);
        travelPage.add(responsiveText(travelPage, "Find patches near your travel arrivals. Review unlocks and supplies before adding."));
        AdviceUi.gap(travelPage, 5);
        travelPage.add(AdviceUi.heading("MAX WALK FROM ARRIVAL"));
        JSpinner travelWalk = new JSpinner(maxWalk.getModel());
        AdviceUi.fullWidth(travelWalk);
        travelPage.add(travelWalk);
        AdviceUi.gap(travelPage, 6);
        JButton scanTravel = AdviceUi.action("Find recommended patches");
        scanTravel.addActionListener(e -> travelScan.run());
        travelPage.add(scanTravel);
        travelPage.add(travelScanStatus);
        AdviceUi.gap(travelPage, 8);
        AdviceUi.fullWidth(travelRows);
        travelPage.add(travelRows);
        applyTravelSuggestions.setVisible(false);
        applyTravelSuggestions.addActionListener(e -> new java.util.ArrayList<>(currentTravelOptions).forEach(addOpportunity));
        travelPage.add(applyTravelSuggestions);
        JButton travelBack = AdviceUi.action("Back");
        travelPage.add(travelBack);
        JButton travelDoneButton = AdviceUi.action("Done choosing patches");
        travelPage.add(travelDoneButton);
        final boolean[] travelFromSetup = { false };
        JButton openTravelSuggestions = AdviceUi.action("Recommended patches");
        JButton openSetup = AdviceUi.action("Setup & scan status");
        JButton doneChoosing = AdviceUi.action("Save choices and return");
        doneChoosing.setVisible(false);
        preferNearby.setToolTipText("Prioritize empty nearby patches when you carry enough planting supplies.");
        preferNearby.setSelected(true); preferNearby.setOpaque(false); preferNearby.setForeground(Color.WHITE);
        preferNearby.addActionListener(e -> preferenceHandler.accept(preferNearby.isSelected()));
        patchReminder.setOpaque(false); patchReminder.setForeground(Color.WHITE);
        patchReminder.setToolTipText("Inspect the Farming Guild flower patch to select it. Experimental; care states may be unknown.");
        patchReminder.addActionListener(e -> patchReminderHandler.accept(patchReminder.isSelected()));
        settingsPage.add(back); settingsPage.add(preferNearby); settingsPage.add(patchReminder); settingsPage.add(openSetup); settingsPage.add(openTravelSuggestions); settingsPage.add(doneChoosing); settingsPage.add(wrapper);
        Consumer<JPanel> showPage = page -> {
            outer.removeAll(); outer.add(page, BorderLayout.NORTH);
            outer.revalidate(); outer.repaint();
        };
        Runnable showHome = () -> showPage.accept(home);
        Runnable showSetup = () -> showPage.accept(setupPage);
        Runnable showSettings = () -> showPage.accept(settingsPage);
        currentPatches.addActionListener(e -> showPage.accept(currentPage));
        currentBack.addActionListener(e -> showHome.run());
        settings.addActionListener(e -> { doneChoosing.setVisible(false); showSettings.run(); });
        travelUpdate.addActionListener(e -> { travelUpdate.setVisible(false); travelFromSetup[0] = false; travelDoneButton.setVisible(false); showPage.accept(travelPage); });
        openTravelSuggestions.addActionListener(e -> { travelUpdate.setVisible(false); travelFromSetup[0] = false; travelDoneButton.setVisible(false); showPage.accept(travelPage); });
        setupTravelSuggestions.addActionListener(e -> { travelFromSetup[0] = true; travelDoneButton.setVisible(true); showPage.accept(travelPage); });
        travelBack.addActionListener(e -> { if (travelFromSetup[0]) showPage.accept(locationsPage); else showSettings.run(); });
        travelBackTop.addActionListener(e -> travelBack.doClick());
        travelDoneButton.addActionListener(e -> { setStepStatus(setupLocationsCheck, true); finishStep.accept("locations");
            if (travelFromSetup[0]) showSetup.run(); else showSettings.run(); });
        storageStep.addActionListener(e -> showPage.accept(storagePage));
        locationsStep.addActionListener(e -> showPage.accept(locationsPage));
        distanceStep.addActionListener(e -> showPage.accept(distancePage));
        storageBack.addActionListener(e -> showSetup.run());
        locationsBack.addActionListener(e -> showSetup.run());
        distanceBack.addActionListener(e -> { setStepStatus(setupTravelCheck, true); finishStep.accept("travel"); showSetup.run(); });
        advanced.addActionListener(e -> { doneChoosing.setVisible(true); showSettings.run(); });
        doneChoosing.addActionListener(e -> { setStepStatus(setupLocationsCheck, true); finishStep.accept("locations"); doneChoosing.setVisible(false); showSetup.run(); });
        openSetup.addActionListener(e -> showSetup.run());
        back.addActionListener(e -> showHome.run());
        done.addActionListener(e -> { finishSetup.run(); showHome.run(); });
        skip.addActionListener(e -> showHome.run());
        if (firstSetup) showSetup.run(); else showHome.run();
        add(outer, BorderLayout.NORTH);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) { rewrapHome(); }
        });
    }

    private static JPanel setupStep(JButton button, JLabel status)
    {
        JPanel row = new JPanel(new BorderLayout(4, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        row.setOpaque(false); row.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        row.add(button, BorderLayout.CENTER); row.add(status, BorderLayout.EAST);
        return row;
    }
    private static void setStepStatus(JLabel label, boolean complete)
    {
        label.setText(complete ? "✓" : "○");
        label.setForeground(complete ? new Color(100, 205, 125) : AdviceUi.MUTED);
        label.setToolTipText(complete ? "Complete" : "Not completed");
    }
    private static void setScanStatus(JLabel label, String name, boolean complete, String pending)
    {
        label.setText(AdviceUi.html((complete ? "✓ " : "○ ") + name + ": " + (complete ? "scanned" : pending)));
        label.setForeground(complete ? new Color(100, 205, 125) : AdviceUi.MUTED);
    }
    private static JLabel responsiveText(JPanel page, String text)
    {
        JLabel label = AdviceUi.detail(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        Runnable update = () -> {
            int width = Math.max(40, page.getWidth() > 0 ? page.getWidth() - 24 : 155);
            String wrapped = "<html><p width='" + width + "'>" + text + "</p></html>";
            if (!wrapped.equals(label.getText())) { label.setText(wrapped); label.revalidate(); }
        };
        page.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) { update.run(); }
        });
        update.run();
        return label;
    }
    private int homeTextWidth()
    {
        return getWidth() > 0 ? Math.max(40, getWidth() - 60) : 140;
    }
    private String homeHtml(String text)
    {
        return "<html><p width='" + homeTextWidth() + "'>" + text + "</p></html>";
    }
    private void rewrapHome()
    {
        int width = homeTextWidth();
        if (width == lastWrapWidth) return;
        lastWrapWidth = width;
        for (JLabel label : new JLabel[]{homeCrop, homeReason, homeDetails, homeDestination, homeMessage, packing, runRouteStatus, alsoStatus})
        {
            String text = label.getText();
            if (text != null && text.startsWith("<html>"))
                label.setText(text.replaceFirst("<p width='[0-9]+'", "<p width='" + width + "'"));
        }
        String growing = homeGrowing.getText();
        if (growing != null && growing.startsWith("<html>"))
        {
            homeGrowing.setText(growing.replaceFirst("<p width='[0-9]+'", "<p width='" + width + "'"));
            homeGrowing.setMaximumSize(new Dimension(Integer.MAX_VALUE, homeGrowing.getPreferredSize().height));
        }
        rebuildRunRows();
    }

    void updateHome(String crop, String details, String destination, String message, boolean routeReady)
    {
        updateHome(crop, details, destination, message, routeReady, false);
    }

    void updateHome(String crop, String details, String destination, String message, boolean routeReady, boolean suppliesNeeded)
    {
        SwingUtilities.invokeLater(() -> {
            homeRecommendationHeading.setText(suppliesNeeded ? "SUPPLIES NEEDED" : message.startsWith("Long walk:") ? "TRAVEL NEEDS REVIEW" : "RECOMMENDED");
            homeRoute.setText(suppliesNeeded ? "Show patch route" : "Show route");
            homeCrop.setText(homeHtml("<b>" + crop + "</b>"));
            homeReason.setText(homeHtml("Best available XP estimate"));
            homeReason.setVisible(false);
            homeDetails.setText(homeHtml(details));
            homeDestination.setText(homeHtml(destination));
            homeMessage.setText(homeHtml(message));
            homeRoute.setEnabled(routeReady);
        });
    }

    void setHighlightHandler(Consumer<Set<Integer>> handler) { highlightHandler = handler; }
    void setSuggestedHighlightHandler(Consumer<Set<Integer>> handler) { suggestedHighlightHandler = handler; }
    void setSuggestExtrasPreference(boolean selected, Consumer<Boolean> handler)
    { suggestExtras.setSelected(selected); suggestExtrasHandler = handler; }
    void setStorageOpen(boolean open) { SwingUtilities.invokeLater(() -> { storageIsOpen = open; updatePacking(); }); }
    void setTravelHandler(Consumer<TravelOpportunity> handler) { addOpportunity = handler; }
    void setTravelScanHandler(Runnable handler) { travelScan = handler; }
    void travelScanStatus(String status) { SwingUtilities.invokeLater(() -> travelScanStatus.setText(homeHtml(status))); }
    void clearTravelUpdate() { SwingUtilities.invokeLater(() -> travelUpdate.setVisible(false)); }
    void travelUnlockChanged() { SwingUtilities.invokeLater(() -> {
        travelScanStatus.setText(homeHtml("Travel or Farming level changed. Scan again to review."));
        travelUpdate.setVisible(true);
    }); }

    void updateTravel(List<TravelOpportunity> opportunities)
    {
        List<TravelOpportunity> snapshot = new java.util.ArrayList<>(opportunities);
        SwingUtilities.invokeLater(() -> {
            StringBuilder key = new StringBuilder();
            for (TravelOpportunity option : snapshot) key.append(option.profile).append(option.id).append(option.details).append(option.patches).append(option.guildTree);
            if (key.toString().equals(travelKey)) return;
            travelKey = key.toString();
            currentTravelOptions = snapshot;
            applyTravelSuggestions.setVisible(!snapshot.isEmpty());
            travelRows.removeAll();
            travelFeedback.clear();
            travelButtons.clear();
            travelRows.setVisible(!snapshot.isEmpty());
            for (TravelOpportunity option : snapshot)
            {
                JPanel row = AdviceUi.card();
                row.add(AdviceUi.heading(option.title));
                String patchNames = ArrivalPatchPlanner.patchNames(option.patches);
                if (!patchNames.isEmpty()) {
                    JLabel patchLabel = responsiveText(row, patchNames);
                    patchLabel.setForeground(Color.WHITE);
                    patchLabel.setFont(patchLabel.getFont().deriveFont(Font.BOLD));
                    row.add(patchLabel);
                }
                String notes = option.details.startsWith(patchNames + ". ")
                    ? option.details.substring(patchNames.length() + 2) : option.details;
                row.add(responsiveText(row, "<b>Notes:</b> " + notes));
                JButton add = AdviceUi.action("Add suggested patches");
                add.addActionListener(e -> addOpportunity.accept(option));
                row.add(add);
                travelButtons.put(option.id, add);
                JLabel feedback = responsiveText(row, "Disabled patches stay off.");
                travelFeedback.put(option.id, feedback);
                row.add(feedback);
                AdviceUi.fullWidth(row); travelRows.add(row); AdviceUi.gap(travelRows, 5);
            }
            travelRows.revalidate(); travelRows.repaint();
        });
    }

    int addTravelPatches(TravelOpportunity option, java.util.function.Predicate<String> allowed,
        boolean allowGuildTree, BiConsumer<TreePatch, Boolean> onChange, FarmPlannerPanel otherPlants)
    {
        int added = otherPlants.addSuggested(option.patches, allowed);
        for (TreePatch tree : TreePatch.values())
        {
            JCheckBox box = boxes.get(tree);
            if (option.patches.contains("TREE_" + tree.name()) && box != null && !box.isSelected() && allowed.test("TREE_" + tree.name()))
            {
                box.setSelected(true);
                onChange.accept(tree, true);
                added++;
            }
        }
        JCheckBox guild = boxes.get(TreePatch.GUILD);
        if (option.guildTree && allowGuildTree && !guild.isSelected())
        {
            guild.setSelected(true);
            onChange.accept(TreePatch.GUILD, true);
            added++;
        }
        return added;
    }

    void travelActionStatus(String id, int added)
    {
        JLabel label = travelFeedback.get(id);
        if (label != null) {
            label.setForeground(added > 0 ? new Color(120, 210, 145) : AdviceUi.MUTED);
            label.setText(homeHtml(added == 0 ? "No new patches added. Already selected or disabled."
                : "Added " + added + " patches. Previously disabled patches stay off."));
            label.revalidate();
        }
        JButton button = travelButtons.get(id);
        if (button != null) button.setText(added == 0 ? "No new patches added" : "Added " + added + " patches");
    }

    void updateTrackedPatches(List<TrackedPatch> items)
    {
        List<TrackedPatch> snapshot = new java.util.ArrayList<>(items);
        SwingUtilities.invokeLater(() -> {
            StringBuilder key = new StringBuilder();
            for (TrackedPatch item : snapshot) key.append(item.title).append('|').append(item.status).append('|').append(item.point).append('|').append(item.ready).append('|').append(item.clearNearby).append(';');
            if (key.toString().equals(trackedKey)) return;
            trackedKey = key.toString();
            currentRows.removeAll(); moreReadyRows.removeAll(); alsoButtons.clear();
            if (snapshot.isEmpty()) currentRows.add(AdviceUi.detail("No planted patches observed. Visit a patch with Time Tracking enabled."));
            int ready = 0;
            for (TrackedPatch item : snapshot) {
                if (!item.ready) continue;
                if (ready++ == 0) {
                    JLabel heading = AdviceUi.heading("READY TO CHECK");
                    heading.setForeground(new Color(221, 171, 93));
                    currentRows.add(heading); AdviceUi.gap(currentRows, 4);
                }
                addCurrentPatch(item);
            }
            boolean otherHeading = false;
            for (TrackedPatch item : snapshot) {
                if (item.ready) continue;
                if (!otherHeading) {
                    if (ready > 0) AdviceUi.gap(currentRows, 8);
                    JLabel heading = AdviceUi.heading("OTHER TRACKED CROPS");
                    heading.setForeground(new Color(221, 171, 93));
                    currentRows.add(heading); AdviceUi.gap(currentRows, 4);
                    otherHeading = true;
                }
                addCurrentPatch(item);
            }
            int suggestions = 0;
            for (TrackedPatch item : snapshot) {
                if (!item.ready && !item.clearNearby) continue;
                String description = item.title + ": " + item.status
                    + (item.clearNearby ? "<br><b>Check and clear if dead</b>" : "")
                    + (item.point == null ? "" : "<br><b>Click to show route</b>");
                JButton also = AdviceUi.action(homeHtml(description));
                also.setHorizontalAlignment(JButton.LEFT); also.setEnabled(item.point != null);
                also.putClientProperty("alsoDescription", item.title + ": " + item.status
                    + (item.clearNearby ? "<br><b>Check and clear if dead</b>" : ""));
                alsoButtons.put(item.point, also);
                updateAlsoButton(item.point, also);
                also.addActionListener(e -> clickAlso(item.point));
                moreReadyRows.add(also); AdviceUi.gap(moreReadyRows, 4); suggestions++;
            }
            alsoCard.setVisible(suggestions == 0);
            homeGrowing.setVisible(suggestions == 0); alsoStatus.setVisible(suggestions == 0);
            currentRows.revalidate(); currentRows.repaint(); moreReadyRows.revalidate(); moreReadyRows.repaint();
        });
    }

    private void addCurrentPatch(TrackedPatch item)
    {
        if (item.point == null) {
            JPanel row = AdviceUi.card();
            JLabel title = responsiveText(row, "<b>" + item.title + "</b>");
            title.setForeground(Color.WHITE);
            row.add(title);
            row.add(responsiveText(row, item.status + "<br>Route unavailable"));
            AdviceUi.fullWidth(row);
            currentRows.add(row);
        } else {
            JButton row = AdviceUi.action("");
            row.setHorizontalAlignment(JButton.LEFT);
            row.getAccessibleContext().setAccessibleName(item.title + ": " + item.status + ". Show route");
            row.setBackground(new Color(45, 45, 45));
            row.setForeground(Color.WHITE);
            row.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 70)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            Runnable rewrap = () -> {
                int width = Math.max(55, currentRows.getWidth() > 0 ? currentRows.getWidth() - 30 : homeTextWidth());
                String stateColor = item.ready ? "#e2c17a" : "#c0c0c0";
                String value = "<html><p width='" + width + "'><b>" + item.title + "</b><br><font color='" + stateColor + "'>"
                    + item.status + "</font><br><font color='#b0b0b0'>Show route ›</font></p></html>";
                if (!value.equals(row.getText())) {
                    row.setText(value);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                    row.revalidate();
                }
            };
            row.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent event) { rewrap.run(); }
            });
            rewrap.run();
            row.addActionListener(e -> { selectedCurrentRoute = item.point; selectedAlso = null; updateAlsoSelection(); currentRouteStatus.setText(homeHtml("Finding route…")); runRoute.accept(item.point); });
            currentRows.add(row);
        }
        AdviceUi.gap(currentRows, 5);
    }

    void updatePatchStates(Map<TreePatch, TreePatchStatus> states, long now)
    {
        SwingUtilities.invokeLater(() -> states.forEach((patch, state) -> {
            JLabel label = patchStates.get(patch);
            label.setText(AdviceUi.html(AdviceUi.patchText(state.display(now))));
        }));

    }
    void updateAlso(String text, WorldPoint point)
    {
        SwingUtilities.invokeLater(() -> {
            if (!java.util.Objects.equals(alsoPoint, point)) {
                alsoStatus.setText(homeHtml(" "));
            }
            alsoPoint = point;
            homeGrowing.putClientProperty("alsoDescription", text);
            homeGrowing.setText(homeHtml(text + (point == null ? "" : point.equals(selectedAlso) ? "<br><b>Click to stop route</b>" : "<br><b>Click to show route</b>")));
            homeGrowing.setEnabled(point != null);
            updateAlsoSelection();
            homeGrowing.setMaximumSize(new Dimension(Integer.MAX_VALUE, homeGrowing.getPreferredSize().height));
            homeGrowing.revalidate();
        });
    }
    void setNearbyPreference(boolean selected, Consumer<Boolean> handler)
    {
        preferNearby.setSelected(selected); preferenceHandler = handler;
    }

    void setPatchReminder(boolean selected, Consumer<Boolean> handler)
    { patchReminder.setSelected(selected); patchReminderHandler = handler; }

    void setHigherXpHandler(Runnable handler) { higherXpRoute = handler; }

    void updateHigherXp(FarmCrop crop)
    {
        SwingUtilities.invokeLater(() -> {
            higherXp.setVisible(crop != null); higherXpStatus.setVisible(crop != null);
            if (crop != null) higherXp.setText(homeHtml("Higher XP: " + crop.name + " · "
                + AdviceUi.xp(crop.xpScore) + "<br><b>Find closest patch</b>"));
            else higherXpStatus.setText(homeHtml(" "));
        });
    }

    void higherXpStatus(String text) { SwingUtilities.invokeLater(() -> higherXpStatus.setText(homeHtml(text))); }

    void setAlsoToggleHandler(Consumer<WorldPoint> handler) { toggleAlsoRoute = handler; }

    private void clickAlso(WorldPoint point)
    {
        boolean stopping = point.equals(selectedAlso);
        selectedAlso = stopping ? null : point;
        updateAlsoSelection();
        String text = stopping ? "Stopping route…" : "Finding route…";
        alsoStatus.setText(homeHtml(text)); readyRouteStatus.setText(homeHtml(text));
        toggleAlsoRoute.accept(point);
    }

    void resetAlsoRoute(String text)
    {
        SwingUtilities.invokeLater(() -> {
            selectedAlso = null; updateAlsoSelection();
            alsoStatus.setText(homeHtml(text)); readyRouteStatus.setText(homeHtml(text));
        });
    }

    private void updateAlsoButton(WorldPoint point, JButton button)
    {
        String description = (String) button.getClientProperty("alsoDescription");
        button.setText(homeHtml(description + (point == null ? "" : point.equals(selectedAlso)
            ? "<br><b>Click to stop route</b>" : "<br><b>Click to show route</b>")));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(point != null && point.equals(selectedAlso) ? new Color(221, 171, 93) : new Color(65, 65, 65)),
            BorderFactory.createEmptyBorder(6, 6, 6, 6)));
    }

    private void updateAlsoSelection()
    {
        alsoButtons.forEach(this::updateAlsoButton);
        if (homeGrowing.getClientProperty("alsoDescription") != null) updateAlsoButton(alsoPoint, homeGrowing);
        boolean selected = alsoPoint != null && alsoPoint.equals(selectedAlso);
        homeGrowing.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(selected ? new Color(221, 171, 93) : new Color(65, 65, 65), selected ? 2 : 1),
            BorderFactory.createEmptyBorder(6, 6, 6, 6)));
    }
    void alsoRouteStatus(WorldPoint point, String text)
    {
        SwingUtilities.invokeLater(() -> {
            if (point != null && point.equals(selectedAlso)) { alsoStatus.setText(homeHtml(text)); readyRouteStatus.setText(homeHtml(text)); currentRouteStatus.setText(homeHtml(text)); }
            if (point != null && point.equals(selectedCurrentRoute)) currentRouteStatus.setText(homeHtml(text));
            if (point != null && point.equals(selectedRunRoute)) runRouteStatus.setText(homeHtml(text));
        });
    }
    void updateRun(WorldPoint first, FarmCrop primary, List<RunOption> options,
        Map<Integer, Integer> bank, Map<Integer, Integer> inventory, boolean bankSeen)
    {
        updateRun(first, primary, options, bank, inventory, bankSeen, java.util.Collections.emptyMap(), false);
    }
    void updateRun(WorldPoint first, FarmCrop primary, List<RunOption> options,
        Map<Integer, Integer> bank, Map<Integer, Integer> inventory, boolean bankSeen, Map<Integer, Integer> vault, boolean vaultSeen)
    {
        Map<Integer, Integer> vaultCopy = new HashMap<>(vault);
        List<RunOption> snapshot = new java.util.ArrayList<>(options);
        Map<Integer, Integer> bankCopy = new HashMap<>(bank), inventoryCopy = new HashMap<>(inventory);
        SwingUtilities.invokeLater(() -> {
            if (java.util.Objects.equals(runFirst, first) && runPrimary != null && runPrimary.itemId == primary.itemId
                && runBank.equals(bankCopy) && runInventory.equals(inventoryCopy) && runBankSeen == bankSeen
                && runVault.equals(vaultCopy) && runVaultSeen == vaultSeen && sameRunOptions(runOptions, snapshot)) return;
            runFirst = first; runPrimary = primary; runOptions = snapshot;
            runSection.setVisible(true);
            runBank = bankCopy; runInventory = inventoryCopy; runBankSeen = bankSeen; runVault = vaultCopy; runVaultSeen = vaultSeen;
            Set<String> available = new HashSet<>();
            for (RunOption option : snapshot) available.add(option.id);
            runSelected.retainAll(available);
            rebuildRunRows();
        });
    }
    private static boolean sameRunOptions(List<RunOption> left, List<RunOption> right)
    {
        if (left.size() != right.size()) return false;
        for (int i = 0; i < left.size(); i++) {
            RunOption a = left.get(i), b = right.get(i);
            if (!a.id.equals(b.id) || a.crop.itemId != b.crop.itemId || a.nearby != b.nearby
                || a.unknown != b.unknown || !a.point.equals(b.point)) return false;
        }
        return true;
    }
    void clearRun()
    {
        SwingUtilities.invokeLater(() -> {
            runFirst = null; runPrimary = null; runOptions = java.util.Collections.emptyList();
            runSection.setVisible(false);
            runSelected.clear(); rebuildRunRows();
        });
    }
    private void rebuildRunRows()
    {
        runRows.removeAll();
        boolean all = runView.getSelectedIndex() == 1;
        int visible = 0;
        for (RunOption option : runOptions)
        {
            if (!all && (runFirst == null || !RunOption.nearby(runFirst, option.point, nearbyTiles))) continue;
            visible++;
            JPanel row = AdviceUi.card();
            JCheckBox box = new JCheckBox(homeHtml(option.label + " · " + option.crop.name
                + " × " + option.crop.quantity + (option.unknown ? "<br>Status unknown · check patch" : "")), runSelected.contains(option.id));
            box.setOpaque(false); box.setForeground(Color.WHITE);
            box.addActionListener(e -> {
                if (box.isSelected()) runSelected.add(option.id); else runSelected.remove(option.id);
                updatePacking();
            });
            row.add(box);
            JButton route = AdviceUi.action("Route to " + option.label);
            route.addActionListener(e -> {
                selectedRunRoute = option.point; selectedAlso = null; updateAlsoSelection();
                runRouteStatus.setText(homeHtml("Finding route…")); runRoute.accept(option.point);
            });
            row.add(route); AdviceUi.fullWidth(row); runRows.add(row); AdviceUi.gap(runRows, 3);
        }
        if (visible == 0) runRows.add(AdviceUi.detail(runPrimary == null ? "Select a destination first."
            : all ? "No other eligible enabled patches found." : "No eligible enabled patches within " + nearbyTiles + " tiles."));
        updatePacking(); runRows.revalidate(); runRows.repaint();
    }
    private void updatePacking()
    {
        if (runPrimary == null) { packing.setText(homeHtml(" ")); packing.setVisible(false); highlightSupplies.setVisible(false);
            suggestExtras.setVisible(false); highlightLegend.setVisible(false);
            highlightHandler.accept(java.util.Collections.emptySet()); suggestedHighlightHandler.accept(java.util.Collections.emptySet()); return; }
        Map<Integer, Integer> amounts = new LinkedHashMap<>();
        Map<Integer, String> names = new HashMap<>();
        amounts.put(runPrimary.itemId, runPrimary.quantity); names.put(runPrimary.itemId, runPrimary.name);
        for (RunOption option : runOptions) if (runSelected.contains(option.id)) {
            amounts.merge(option.crop.itemId, option.crop.quantity, Integer::sum);
            names.put(option.crop.itemId, option.crop.name);
        }
        StringBuilder text = new StringBuilder("<b>Bring for selected patches</b>");
        Set<Integer> missingItems = new HashSet<>();
        for (Map.Entry<Integer, Integer> item : amounts.entrySet()) {
            int id = item.getKey(), need = item.getValue(), carried = runInventory.getOrDefault(id, 0);
            int missing = Math.max(0, need - carried), available = runBank.getOrDefault(id, 0);
            if (missing > 0) missingItems.add(id);
            text.append(missing == 0 ? "<br><font color='#78d291'>✓ " : "<br>").append(need).append(" × ").append(names.get(id))
                .append(" (in inventory: ").append(carried).append(")");
            if (missing == 0) text.append("</font>");
            if (missing > 0) {
                int inVault = runVault.getOrDefault(id, 0);
                if (runVaultSeen && inVault > 0) text.append(" · ").append(inVault).append(" in seed vault");
                if (runBankSeen && available > 0) text.append(" · ").append(available).append(" in bank");
                int known = available + inVault;
                if (known >= missing) text.append(" · withdraw ").append(missing);
                else if (runBankSeen && runVaultSeen) text.append(" · short ").append(missing - known);
                else if (runBankSeen && !runVaultSeen && available < missing) text.append(" · withdraw ").append(Math.min(missing, available)).append(" · short ").append(missing - available).append(" in bank · seed vault not scanned");
                else text.append(" · check storage");
            }
        }
        Set<FarmType> cropTypes = new HashSet<>(); cropTypes.add(runPrimary.type);
        for (RunOption option : runOptions) if (runSelected.contains(option.id)) cropTypes.add(option.crop.type);
        List<SuggestedSupplies.Suggestion> suggestions = suggestExtras.isSelected()
            ? SuggestedSupplies.find(cropTypes, runBank, runInventory) : java.util.Collections.emptyList();
        Set<Integer> suggestedItems = new HashSet<>();
        if (!suggestions.isEmpty()) {
            text.append("<br><br><font color='#75c4ff'><b>Also consider from bank:</b> ");
            for (int i = 0; i < suggestions.size(); i++) {
                if (i > 0) text.append(", ");
                text.append(suggestions.get(i).label); suggestedItems.add(suggestions.get(i).id);
            }
            text.append("</font><br>Check tools and unlocks; leprechaun storage not checked.");
        }
        packing.setText(homeHtml(text.toString()));
        packing.setVisible(true);
        highlightSupplies.setVisible(storageIsOpen);
        suggestExtras.setVisible(storageIsOpen);
        highlightLegend.setVisible(storageIsOpen && highlightSupplies.isSelected() && suggestExtras.isSelected());
        highlightHandler.accept(highlightSupplies.isSelected() && storageIsOpen ? missingItems : java.util.Collections.emptySet());
        suggestedHighlightHandler.accept(highlightSupplies.isSelected() && storageIsOpen ? suggestedItems : java.util.Collections.emptySet());
    }
    void updateVaultStatus(boolean scanned) { SwingUtilities.invokeLater(() ->
        setScanStatus(setupVaultStatus, "Seed vault", scanned, "open to scan")); }
    void routeStatus(String message) { SwingUtilities.invokeLater(() -> routeStatus.setText(AdviceUi.html(message))); }
    void update(boolean scanned, boolean inventoryScanned, boolean bankScanned, int farmingLevel, int oakCount, int willowCount, CropRecommendation best)
    {
        update(scanned, inventoryScanned, bankScanned, false, farmingLevel, oakCount, willowCount, best);
    }
    void update(boolean scanned, boolean inventoryScanned, boolean bankScanned, boolean vaultScanned,
        int farmingLevel, int oakCount, int willowCount, CropRecommendation best)
    {
        SwingUtilities.invokeLater(() -> {
            setStepStatus(setupStorageCheck, bankScanned);
            setScanStatus(setupInventoryStatus, "Inventory", inventoryScanned, "waiting to scan");
            setScanStatus(setupBankStatus, "Bank", bankScanned, "open your bank to scan");
            status.setText(AdviceUi.html(scanned ? (inventoryScanned ? "Inventory scanned" : "Inventory not scanned")
                + " · " + (bankScanned ? "Bank scanned" : "Bank not scanned")
                + " · " + (vaultScanned ? "Seed vault scanned" : "Seed vault not scanned")
                + " · Farming " + farmingLevel : "Open your bank or seed vault to scan."));
            status.setToolTipText(scanned ? "Oak: " + oakCount + " · Willow: " + willowCount : null);
            advice.setText(!scanned ? "No bank scan yet" : best != null ? best.name : "No eligible saplings");
            xp.setText(AdviceUi.html(best == null ? " " : AdviceUi.xp(best.xp) + " estimated"));
        });
    }
}
