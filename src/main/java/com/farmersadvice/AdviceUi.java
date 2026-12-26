package com.farmersadvice;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;

/** Small, consistent building blocks sized for RuneLite's narrow sidebar. */
final class AdviceUi
{
    static final Color MUTED = new Color(175, 175, 175);
    private AdviceUi() { }

    static JPanel column()
    {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(ColorScheme.DARK_GRAY_COLOR);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    static JPanel card()
    {
        JPanel panel = column();
        panel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        return panel;
    }

    static JLabel heading(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static JLabel detail(String text)
    {
        JLabel label = new JLabel(html(text));
        label.setForeground(MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static String html(String text)
    {
        return "<html><p width='120'>" + text + "</p></html>";
    }

    static String xp(double value)
    {
        return java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(Math.round(value)) + " XP";
    }

    static String patchText(String text)
    {
        return text.replace("Unknown — visit with Time Tracking enabled", "Unknown — visit patch")
            .replace(" (last seen ", " · seen ").replace(" ago)", " ago");
    }

    static void fullWidth(JComponent component)
    {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component instanceof JPanel
            ? Integer.MAX_VALUE : component.getPreferredSize().height));
    }

    static void gap(JPanel panel, int size) { panel.add(Box.createVerticalStrut(size)); }

    static JPanel patchRow(JCheckBox box, JLabel state)
    {
        JPanel row = card();
        row.setBorder(BorderFactory.createEmptyBorder(4, 6, 5, 6));
        box.setOpaque(false);
        box.setForeground(Color.WHITE);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        state.setBorder(BorderFactory.createEmptyBorder(0, 21, 0, 0));
        row.add(box);
        row.add(state);
        fullWidth(row);
        return row;
    }

    static JButton action(String text)
    {
        JButton button = new JButton(text);
        fullWidth(button);
        return button;
    }
}
