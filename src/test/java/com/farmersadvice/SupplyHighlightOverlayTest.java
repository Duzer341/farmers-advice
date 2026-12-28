package com.farmersadvice;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Collections;
import net.runelite.api.ItemComposition;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

public class SupplyHighlightOverlayTest
{
    @Test public void requiredIsOrangeSuggestedIsBlueAndPlaceholdersAreIgnored()
    {
        ItemManager manager = mock(ItemManager.class);
        ItemComposition item = mock(ItemComposition.class);
        when(item.getPlaceholderTemplateId()).thenReturn(-1);
        when(manager.getItemComposition(anyInt())).thenReturn(item);
        when(manager.canonicalize(anyInt())).thenAnswer(a -> a.getArgument(0));
        SupplyHighlightOverlay overlay = new SupplyHighlightOverlay(manager);
        overlay.setMissing(Collections.singleton(123));
        overlay.setSuggested(new java.util.HashSet<>(java.util.Arrays.asList(123, 456)));
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        WidgetItem widget = new WidgetItem(123, 1, new Rectangle(2, 2, 20, 20), null, null);
        overlay.renderItemOverlay(image.createGraphics(), 123, widget);
        assertEquals(new Color(255, 215, 70).getRGB(), image.getRGB(2, 2));
        image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        overlay.renderItemOverlay(image.createGraphics(), 456, widget);
        assertEquals(new Color(90, 183, 255).getRGB(), image.getRGB(2, 2));
        when(item.getPlaceholderTemplateId()).thenReturn(1);
        image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        overlay.renderItemOverlay(image.createGraphics(), 456, widget);
        assertEquals(0, image.getRGB(2, 2));
    }
}
