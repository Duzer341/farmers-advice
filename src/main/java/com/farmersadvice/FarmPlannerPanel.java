package com.farmersadvice;

import com.farmersadvice.tracking.FarmObservation;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

final class FarmPlannerPanel extends JPanel
{
    private final List<FarmPatch> patches = FarmPatch.all();
    private FarmType selectedType = FarmType.HERB;
    private final JLabel recommendation = AdviceUi.detail("Open your bank to scan.");
    private final JLabel routeStatus = AdviceUi.detail("Choose accessible locations below.");
    private final JPanel rows = AdviceUi.column();
    private final Map<String, Boolean> enabled = new HashMap<>();
    private final Map<String, FarmObservation> observations = new HashMap<>();
    private final Map<String, JLabel> stateLabels = new HashMap<>();
    private Map<Integer, Integer> bank = Collections.emptyMap();
    private int level;
    private boolean scanned;
    private final Consumer<List<FarmPatch>> route;
    private final BiConsumer<FarmPatch, Boolean> onChange;
    private final Map<FarmType, List<FarmPatch>> grouped = new EnumMap<>(FarmType.class);

    FarmPlannerPanel(Map<String, Boolean> initial, Consumer<List<FarmPatch>> route, BiConsumer<FarmPatch, Boolean> onChange)
    {
        this.route = route; this.onChange = onChange; enabled.putAll(initial);
        for (FarmPatch patch : patches) grouped.computeIfAbsent(patch.type, ignored -> new ArrayList<>()).add(patch);
        setLayout(new BorderLayout());
        JPanel content = AdviceUi.column();
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 8));
        JPanel suggestion = AdviceUi.card();
        suggestion.add(AdviceUi.heading("AVAILABLE ITEMS"));
        AdviceUi.gap(suggestion, 5);
        suggestion.add(recommendation);
        JLabel assumptions = AdviceUi.detail("Healthy crop XP; yields vary.");
        assumptions.setToolTipText("Scores estimate healthy planting and harvesting; they are not XP per hour.");
        suggestion.add(assumptions);
        AdviceUi.fullWidth(suggestion);
        content.add(suggestion);
        AdviceUi.gap(content, 10);
        JButton find = AdviceUi.action("Route to closest patch");
        find.addActionListener(e -> {
            List<FarmPatch> selected = new ArrayList<>();
            FarmType type = selectedType;
            for (FarmPatch patch : grouped.getOrDefault(type, Collections.emptyList()))
                if (patch.point != null && patch.allowedAtLevel(level) && enabled.getOrDefault(patch.id, false)) selected.add(patch);
            route.accept(selected);
        });
        content.add(find);
        AdviceUi.gap(content, 3);
        content.add(routeStatus);
        AdviceUi.gap(content, 10);
        content.add(AdviceUi.heading("PATCHES"));
        content.add(AdviceUi.detail("Tick locations you can access."));
        AdviceUi.gap(content, 5);
        content.add(rows);
        add(content, BorderLayout.NORTH);
        rebuild();
    }

    void applyPreset(java.util.Set<String> selected)
    {
        for (FarmPatch patch : patches)
        {
            boolean value = selected.contains(patch.id);
            if (enabled.getOrDefault(patch.id, false) != value)
            {
                enabled.put(patch.id, value);
                onChange.accept(patch, value);
            }
        }
        rebuild();
    }

    int addSuggested(java.util.Set<String> selected, java.util.function.Predicate<String> allowed)
    {
        int added = 0;
        for (FarmPatch patch : patches)
        {
            if (selected.contains(patch.id) && !enabled.getOrDefault(patch.id, false) && allowed.test(patch.id))
            {
                enabled.put(patch.id, true);
                onChange.accept(patch, true);
                added++;
            }
        }
        rebuild();
        return added;
    }

    void selectType(FarmType type)
    {
        if (type == null || type == FarmType.TREE) return;
        selectedType = type;
        routeStatus.setText(AdviceUi.html("Choose accessible locations below."));
        rebuild();
    }

    private void rebuild()
    {
        FarmType selected = selectedType;
        if (selected == null) return;
        refreshRecommendation(selected);
        rows.removeAll();
        stateLabels.clear();
        long now = java.time.Instant.now().getEpochSecond();
        for (FarmPatch patch : grouped.getOrDefault(selected, Collections.emptyList()))
        {
            JCheckBox box = new JCheckBox(patch.label, enabled.getOrDefault(patch.id, false));
            box.setEnabled(patch.point != null);
            if (patch.point == null) box.setToolTipText("Routing location not verified yet");
            box.addActionListener(e -> { enabled.put(patch.id, box.isSelected()); onChange.accept(patch, box.isSelected()); });
            FarmObservation observation = observations.getOrDefault(patch.id, FarmObservation.unknown());
            JLabel value = AdviceUi.detail(AdviceUi.patchText(observation.display(now)));
            rows.add(AdviceUi.patchRow(box, value));
            AdviceUi.gap(rows, 3);
            stateLabels.put(patch.id, value);
        }
        if (!grouped.containsKey(selected)) rows.add(new JLabel("No locations mapped yet."));
        rows.revalidate(); rows.repaint();
    }

    private void refreshRecommendation(FarmType selected)
    {
        FarmCrop best = scanned ? FarmCropCatalog.best(selected, level, bank) : null;
        if (!scanned) recommendation.setText(AdviceUi.html("Open your bank to scan."));
        else if (best == null) recommendation.setText(AdviceUi.html("No eligible items found for this patch type."));
        else recommendation.setText(AdviceUi.html("<b>" + best.name + "</b><br>" + bank.get(best.itemId) + " available · "
            + best.quantity + " per patch<br>" + AdviceUi.xp(best.xpScore) + " estimated"));
    }

    void update(boolean bankSeen, int farmingLevel, Map<Integer, Integer> items, Map<String, FarmObservation> states)
    {
        Map<Integer, Integer> bankCopy = new HashMap<>(items);
        Map<String, FarmObservation> statesCopy = new LinkedHashMap<>(states);
        SwingUtilities.invokeLater(() -> { scanned = bankSeen; level = farmingLevel; bank = bankCopy;
            observations.clear(); observations.putAll(statesCopy);
            FarmType selected = selectedType;
            if (selected != null) refreshRecommendation(selected);
            long now = java.time.Instant.now().getEpochSecond();
            stateLabels.forEach((id, label) -> label.setText(AdviceUi.html(AdviceUi.patchText(observations.getOrDefault(id, FarmObservation.unknown()).display(now)))));
        });
    }
    void routeStatus(String text) { SwingUtilities.invokeLater(() -> routeStatus.setText(AdviceUi.html(text))); }
}
