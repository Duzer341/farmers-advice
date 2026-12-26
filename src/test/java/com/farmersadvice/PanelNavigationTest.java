package com.farmersadvice;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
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
            FarmersAdvicePanel panel = new FarmersAdvicePanel(EnumSet.noneOf(TreePatch.class), ignored -> { }, (patch, enabled) -> { }, plants, () -> { });
            find(panel, JButton.class).stream().filter(b -> b.getText().equals("Patch settings")).findFirst().get().doClick();
            List<JComboBox> selectors = find(panel, JComboBox.class);
            assertEquals(1, selectors.size());
            JComboBox selector = selectors.get(0);
            assertEquals(FarmType.TREE, selector.getSelectedItem());
            selector.setSelectedItem(FarmType.HERB);
            JCheckBox first = find(panel, JCheckBox.class).get(0);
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
