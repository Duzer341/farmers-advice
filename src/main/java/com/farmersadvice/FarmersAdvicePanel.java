package com.farmersadvice;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.JTabbedPane;
import net.runelite.client.ui.PluginPanel;

final class FarmersAdvicePanel extends PluginPanel
{
    private final JLabel status = new JLabel("Open your bank to scan.");
    private final JLabel level = new JLabel("Farming level: --");
    private final JLabel oak = new JLabel("Oak saplings: --");
    private final JLabel willow = new JLabel("Willow saplings: --");
    private final JLabel advice = new JLabel("Open your bank to begin.");
    private final JLabel xp = new JLabel(" ");
    private final JLabel routeStatus = new JLabel("<html>Select patches, then find a route.</html>");
    private final Map<TreePatch, JCheckBox> boxes = new EnumMap<>(TreePatch.class);
    private final Map<TreePatch, JLabel> patchStates = new EnumMap<>(TreePatch.class);

    FarmersAdvicePanel(Set<TreePatch> enabled, Consumer<Set<TreePatch>> route,
        BiConsumer<TreePatch, Boolean> onChange, FarmPlannerPanel otherPlants)
    {
        setLayout(new BorderLayout());
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        JLabel title = new JLabel("Farmer's Advice — Preview");
        title.setForeground(Color.WHITE);
        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(status); content.add(level); content.add(oak); content.add(willow);
        content.add(Box.createVerticalStrut(8));
        content.add(new JLabel("Tree patch recommendation")); content.add(advice); content.add(xp);
        content.add(new JLabel("Regular tree saplings only."));
        content.add(Box.createVerticalStrut(12));
        content.add(new JLabel("Enabled tree patches"));
        for (TreePatch patch : TreePatch.values())
        {
            JCheckBox box = new JCheckBox(patch.label, enabled.contains(patch));
            box.setOpaque(false);
            box.addActionListener(e -> onChange.accept(patch, box.isSelected()));
            boxes.put(patch, box);
            content.add(box);
            JLabel patchState = new JLabel("<html>Unknown — visit with Time Tracking enabled</html>");
            patchState.setBorder(BorderFactory.createEmptyBorder(0, 22, 6, 0));
            patchStates.put(patch, patchState);
            content.add(patchState);
        }
        JButton find = new JButton("Route to closest tree patch");
        find.addActionListener(e -> {
            Set<TreePatch> selected = EnumSet.noneOf(TreePatch.class);
            boxes.forEach((patch, box) -> { if (box.isSelected()) selected.add(patch); });
            route.accept(selected);
        });
        content.add(Box.createVerticalStrut(8));
        content.add(find);
        content.add(routeStatus);
        content.add(new JLabel("<html>Times are estimates; disease can delay growth. Check patch access yourself.</html>"));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Trees", content);
        tabs.addTab("Other plants", otherPlants);
        add(tabs, BorderLayout.NORTH);
    }

    void updatePatchStates(Map<TreePatch, TreePatchStatus> states, long now)
    {
        SwingUtilities.invokeLater(() -> states.forEach((patch, state) ->
            patchStates.get(patch).setText("<html>" + state.display(now) + "</html>")));
    }

    void routeStatus(String message)
    {
        SwingUtilities.invokeLater(() -> routeStatus.setText("<html>" + message + "</html>"));
    }

    void update(boolean scanned, int farmingLevel, int oakCount, int willowCount, CropRecommendation best)
    {
        SwingUtilities.invokeLater(() -> {
            status.setText(scanned ? "Bank scanned this session" : "Open your bank to scan.");
            level.setText("Farming level: " + (farmingLevel > 0 ? farmingLevel : "--"));
            oak.setText("Oak saplings: " + (scanned ? Integer.toString(oakCount) : "--"));
            willow.setText("Willow saplings: " + (scanned ? Integer.toString(willowCount) : "--"));
            if (!scanned) advice.setText("Open your bank to begin.");
            else if (best != null) advice.setText(best.name);
            else advice.setText("No eligible tree saplings found.");
            xp.setText(best == null ? " " : "Healthy tree XP: " + best.xp);
        });
    }
}
