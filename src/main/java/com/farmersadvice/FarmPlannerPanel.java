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
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

final class FarmPlannerPanel extends JPanel
{
    private final List<FarmPatch> patches = FarmPatch.all();
    private final JComboBox<FarmType> category = new JComboBox<>();
    private final JLabel recommendation = new JLabel("<html>Open your bank to scan.</html>");
    private final JLabel routeStatus = new JLabel("<html>Select accessible locations to route.</html>");
    private final JPanel rows = new JPanel();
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
        JPanel content = new JPanel(); content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(10, 7, 10, 7));
        content.add(new JLabel("Choose a patch type"));
        for (FarmType type : FarmType.values()) if (type != FarmType.TREE) category.addItem(type);
        category.addActionListener(e -> rebuild());
        content.add(category); content.add(Box.createVerticalStrut(8));
        content.add(recommendation);
        content.add(new JLabel("<html>XP comparisons assume a healthy crop; yields and unlocks vary.</html>"));
        content.add(Box.createVerticalStrut(8));
        content.add(new JLabel("Enable locations you can access:"));
        content.add(new JLabel("<html>Locations start disabled. Unmapped patches cannot be routed yet.</html>"));
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS)); content.add(rows);
        JButton find = new JButton("Route to closest enabled patch");
        find.addActionListener(e -> {
            List<FarmPatch> selected = new ArrayList<>();
            FarmType type = (FarmType) category.getSelectedItem();
            for (FarmPatch patch : grouped.getOrDefault(type, Collections.emptyList()))
                if (patch.point != null && enabled.getOrDefault(patch.id, false)) selected.add(patch);
            route.accept(selected);
        });
        content.add(find); content.add(routeStatus);
        add(content, BorderLayout.NORTH);
        rebuild();
    }

    private void rebuild()
    {
        FarmType selected = (FarmType) category.getSelectedItem();
        if (selected == null) return;
        refreshRecommendation(selected);
        rows.removeAll();
        stateLabels.clear();
        long now = java.time.Instant.now().getEpochSecond();
        for (FarmPatch patch : grouped.getOrDefault(selected, Collections.emptyList()))
        {
            JCheckBox box = new JCheckBox(patch.label, enabled.getOrDefault(patch.id, false));
            box.setOpaque(false); box.setEnabled(patch.point != null);
            box.addActionListener(e -> { enabled.put(patch.id, box.isSelected()); onChange.accept(patch, box.isSelected()); });
            rows.add(box);
            FarmObservation observation = observations.getOrDefault(patch.id, FarmObservation.unknown());
            JLabel value = new JLabel("<html>" + observation.display(now) + "</html>");
            value.setBorder(BorderFactory.createEmptyBorder(0, 22, 5, 0)); rows.add(value);
            stateLabels.put(patch.id, value);
        }
        if (!grouped.containsKey(selected)) rows.add(new JLabel("No locations mapped yet."));
        rows.revalidate(); rows.repaint();
    }

    private void refreshRecommendation(FarmType selected)
    {
        FarmCrop best = scanned ? FarmCropCatalog.best(selected, level, bank) : null;
        if (!scanned) recommendation.setText("<html>Open your bank to scan.</html>");
        else if (best == null) recommendation.setText("<html>No eligible supported items in your bank for this type.</html>");
        else recommendation.setText("<html>Suggested: " + best.name + " (" + bank.get(best.itemId) + " in bank; "
            + best.quantity + " per patch). XP score: " + best.xpScore + ".</html>");
    }

    void update(boolean bankSeen, int farmingLevel, Map<Integer, Integer> items, Map<String, FarmObservation> states)
    {
        Map<Integer, Integer> bankCopy = new HashMap<>(items);
        Map<String, FarmObservation> statesCopy = new LinkedHashMap<>(states);
        SwingUtilities.invokeLater(() -> { scanned = bankSeen; level = farmingLevel; bank = bankCopy;
            observations.clear(); observations.putAll(statesCopy);
            FarmType selected = (FarmType) category.getSelectedItem();
            if (selected != null) refreshRecommendation(selected);
            long now = java.time.Instant.now().getEpochSecond();
            stateLabels.forEach((id, label) -> label.setText("<html>" + observations.getOrDefault(id, FarmObservation.unknown()).display(now) + "</html>"));
        });
    }
    void routeStatus(String text) { SwingUtilities.invokeLater(() -> routeStatus.setText("<html>" + text + "</html>")); }
}
