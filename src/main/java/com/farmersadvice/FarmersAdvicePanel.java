package com.farmersadvice;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;

final class FarmersAdvicePanel extends PluginPanel
{
    private final JLabel status = new JLabel("Open your bank to scan.");
    private final JLabel level = new JLabel("Farming level: --");
    private final JLabel oak = new JLabel("Oak saplings: --");
    private final JLabel willow = new JLabel("Willow saplings: --");
    private final JLabel advice = new JLabel("Open your bank to begin.");
    private final JLabel xp = new JLabel(" ");

    FarmersAdvicePanel()
    {
        setLayout(new BorderLayout());
        JPanel content = new JPanel(new GridLayout(0, 1, 0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        JLabel title = new JLabel("Farmer's Advice — Preview");
        title.setForeground(Color.WHITE);
        content.add(title);
        content.add(status);
        content.add(level);
        content.add(oak);
        content.add(willow);
        content.add(new JLabel("Tree patch recommendation"));
        content.add(advice);
        content.add(xp);
        content.add(new JLabel("Only oak and willow saplings supported."));
        add(content, BorderLayout.NORTH);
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
            else if (oakCount > 0 || willowCount > 0) advice.setText("Farming level too low.");
            else advice.setText("No supported saplings found.");
            xp.setText(best == null ? " " : "Healthy tree XP: " + best.xp);
        });
    }
}
