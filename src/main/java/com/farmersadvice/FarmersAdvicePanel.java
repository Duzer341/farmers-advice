package com.farmersadvice;

import java.awt.BorderLayout;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;

final class FarmersAdvicePanel extends PluginPanel
{
    private final JLabel status = AdviceUi.detail("Open your bank to scan.");
    private final JLabel advice = AdviceUi.heading("No bank scan yet");
    private final JLabel xp = AdviceUi.detail("Open your bank to see suggestions.");
    private final JLabel routeStatus = AdviceUi.detail("Choose accessible locations below.");
    private final Map<TreePatch, JCheckBox> boxes = new EnumMap<>(TreePatch.class);
    private final Map<TreePatch, JLabel> patchStates = new EnumMap<>(TreePatch.class);

    FarmersAdvicePanel(Set<TreePatch> enabled, Consumer<Set<TreePatch>> route,
        BiConsumer<TreePatch, Boolean> onChange, FarmPlannerPanel otherPlants)
    {
        setLayout(new BorderLayout());
        JPanel content = AdviceUi.column();
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 8));
        JPanel suggestion = AdviceUi.card();
        suggestion.add(AdviceUi.heading("BANK RECOMMENDATION"));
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
        content.add(AdviceUi.detail("Tick accessible patches. Growing or diseased trees are skipped."));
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
        add(wrapper, BorderLayout.NORTH);
    }

    void updatePatchStates(Map<TreePatch, TreePatchStatus> states, long now)
    {
        SwingUtilities.invokeLater(() -> states.forEach((patch, state) -> {
            JLabel label = patchStates.get(patch);
            label.setText(AdviceUi.html(AdviceUi.patchText(state.display(now))));
        }));
    }
    void routeStatus(String message) { SwingUtilities.invokeLater(() -> routeStatus.setText(AdviceUi.html(message))); }
    void update(boolean scanned, int farmingLevel, int oakCount, int willowCount, CropRecommendation best)
    {
        SwingUtilities.invokeLater(() -> {
            status.setText(AdviceUi.html(scanned ? "Bank scanned · Farming " + farmingLevel : "Open your bank to scan."));
            status.setToolTipText(scanned ? "Oak: " + oakCount + " · Willow: " + willowCount : null);
            advice.setText(!scanned ? "No bank scan yet" : best != null ? best.name : "No eligible saplings");
            xp.setText(AdviceUi.html(best == null ? " " : "Healthy tree XP: " + best.xp));
        });
    }
}
