package com.farmersadvice;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/** Draws only over visible storage widgets; never changes inventory or bank state. */
final class SupplyHighlightOverlay extends WidgetItemOverlay
{
    private final ItemManager items;
    private volatile Set<Integer> missing = Collections.emptySet();
    private volatile Set<Integer> suggested = Collections.emptySet();
    @Inject SupplyHighlightOverlay(ItemManager items)
    {
        this.items = items;
        showOnBank();
        showOnInterfaces(InterfaceID.SEED_VAULT);
    }
    void setMissing(Set<Integer> ids) { missing = Collections.unmodifiableSet(new HashSet<>(ids)); }
    void setSuggested(Set<Integer> ids) { suggested = Collections.unmodifiableSet(new HashSet<>(ids)); }
    @Override public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
    {
        if (itemId < 0 || widgetItem.getQuantity() <= 0 || items.getItemComposition(itemId).getPlaceholderTemplateId() != -1
            ) return;
        int id = items.canonicalize(itemId);
        boolean required = missing.contains(id);
        if (!required && !suggested.contains(id)) return;
        Rectangle r = widgetItem.getCanvasBounds();
        if (r == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(required ? new Color(245, 201, 65, 65) : new Color(79, 169, 236, 65)); g.fill(r);
            g.setColor(required ? new Color(255, 215, 70) : new Color(90, 183, 255)); g.setStroke(new BasicStroke(2f));
            g.drawRect(r.x, r.y, Math.max(0, r.width - 1), Math.max(0, r.height - 1));
        } finally { g.dispose(); }
    }
}
