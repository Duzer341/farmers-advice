package com.farmersadvice;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Locale;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.Point;
import net.runelite.api.Perspective;
import net.runelite.api.Skill;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Experimental inspection-selected patch reminder. Never issues game input. */
final class PatchReminderOverlay extends Overlay
{
    private final Client client;
    private final ItemManager items;
    private boolean enabled;
    private WorldPoint pendingInspect, selected;
    private FarmType pendingType, selectedType;
    private java.util.function.BiPredicate<FarmType, WorldPoint> locationEnabled = (type, point) -> false;
    private long pendingUntil, lastEvidence;
    private PatchCareReminder.PatchState patch = PatchCareReminder.PatchState.UNKNOWN;
    private PatchCareReminder.CareState water = PatchCareReminder.CareState.UNKNOWN;
    private PatchCareReminder.CareState compost = PatchCareReminder.CareState.UNKNOWN;
    private String pendingCare = "";

    @Inject PatchReminderOverlay(Client client, ItemManager items)
    {
        this.client = client; this.items = items;
        setPosition(OverlayPosition.DYNAMIC); setLayer(OverlayLayer.ABOVE_SCENE);
    }
    void setLocationEnabled(java.util.function.BiPredicate<FarmType, WorldPoint> allowed) { locationEnabled = allowed; }
    void setEnabled(boolean value) { enabled = value; if (!value) clear(); }
    void clear() { pendingInspect = selected = null; pendingType = selectedType = null; pendingCare = ""; patch = PatchCareReminder.PatchState.UNKNOWN;
        water = compost = PatchCareReminder.CareState.UNKNOWN; pendingUntil = lastEvidence = 0; }

    void clicked(MenuOptionClicked event, long now)
    {
        if (!enabled || client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null) return;
        expire(now);
        MenuAction action = event.getMenuAction();
        boolean inspect = "Inspect".equalsIgnoreCase(event.getMenuOption()) && (action == MenuAction.GAME_OBJECT_FIRST_OPTION
            || action == MenuAction.GAME_OBJECT_SECOND_OPTION || action == MenuAction.GAME_OBJECT_THIRD_OPTION
            || action == MenuAction.GAME_OBJECT_FOURTH_OPTION || action == MenuAction.GAME_OBJECT_FIFTH_OPTION);
        boolean use = action == MenuAction.WIDGET_TARGET_ON_GAME_OBJECT || action == MenuAction.ITEM_USE_ON_GAME_OBJECT;
        if (!inspect && !use) return;
        WorldPoint point = WorldPoint.fromScene(client, event.getParam0(), event.getParam1(), client.getPlane());
        if (point == null || client.getLocalPlayer().getWorldLocation() == null
            || point.distanceTo(client.getLocalPlayer().getWorldLocation()) > 12) return;
        if (inspect) {
            FarmType type = PatchReminderKinds.target(event.getMenuTarget());
            if (type == null || !locationEnabled.test(type, point)) return;
            pendingInspect = point; pendingType = type; pendingCare = ""; pendingUntil = now + 10000; return;
        }
        pendingInspect = null; pendingType = null;
        if (selected == null || point.getPlane() != selected.getPlane() || point.distanceTo(selected) > 1) return;
        int id = event.getItemId();
        Widget widget = client.getSelectedWidget();
        if (widget != null && widget.getItemId() >= 0) id = widget.getItemId();
        pendingCare = isWater(id) ? "water" : isCompost(id) ? "compost" : isPlantingItem(id, selectedType) ? "seed" : "";
        if ("water".equals(pendingCare)) water = PatchCareReminder.CareState.UNKNOWN;
        if ("compost".equals(pendingCare)) compost = PatchCareReminder.CareState.UNKNOWN;
        pendingUntil = now + 10000;
    }

    void message(String message, long now)
    {
        if (!enabled || message == null) return;
        expire(now);
        String text = message.replaceAll("<[^>]*>", "").toLowerCase(Locale.ROOT);
        if (pendingInspect != null && now <= pendingUntil && pendingType != null && text.contains("this is") && PatchReminderKinds.named(text) == pendingType)
        {
            selected = pendingInspect; selectedType = pendingType; pendingInspect = null; pendingType = null; lastEvidence = now;
            patch = text.contains("growing in it") ? PatchCareReminder.PatchState.GROWING
                : text.contains("empty") ? PatchCareReminder.PatchState.EMPTY : PatchCareReminder.PatchState.UNKNOWN;
            compost = text.contains("soil has not been treated") ? PatchCareReminder.CareState.NEEDED
                : text.contains("soil has been treated with") && text.contains("compost")
                    ? PatchCareReminder.CareState.DONE : PatchCareReminder.CareState.UNKNOWN;
            water = PatchCareReminder.CareState.UNKNOWN;
            return;
        }
        if (selected == null || pendingCare.isEmpty() || now > pendingUntil) return;
        if ("seed".equals(pendingCare) && text.startsWith("you plant "))
        { patch = PatchCareReminder.PatchState.GROWING; water = PatchReminderKinds.waterable(selectedType) ? PatchCareReminder.CareState.NEEDED : PatchCareReminder.CareState.UNKNOWN; lastEvidence = now; pendingCare = ""; }
        else if ("compost".equals(pendingCare) && text.startsWith("you treat the ") && text.contains("compost"))
        { compost = PatchCareReminder.CareState.DONE; lastEvidence = now; pendingCare = ""; }
        else if ("water".equals(pendingCare) && (text.contains("has been watered") || text.contains("soil is watered")))
        { water = PatchCareReminder.CareState.DONE; lastEvidence = now; pendingCare = ""; }
    }
    private void expire(long now)
    {
        if (pendingUntil > 0 && now > pendingUntil) { pendingInspect = null; pendingType = null; pendingCare = ""; pendingUntil = 0; }
        if (selected != null && now - lastEvidence > 120000) clear();
    }

    private static boolean isWater(int id) { return id == ItemID.WATERING_CAN_1 || id == ItemID.WATERING_CAN_2
        || id == ItemID.WATERING_CAN_3 || id == ItemID.WATERING_CAN_4 || id == ItemID.WATERING_CAN_5
        || id == ItemID.WATERING_CAN_6 || id == ItemID.WATERING_CAN_7 || id == ItemID.WATERING_CAN_8; }
    private static boolean isCompost(int id) { return id == ItemID.BUCKET_COMPOST || id == ItemID.BUCKET_SUPERCOMPOST || id == ItemID.BUCKET_ULTRACOMPOST; }
    private static boolean isPlantingItem(int id, FarmType type) { return type != null && FarmCropCatalog.all().stream().anyMatch(c -> c.type == type && c.itemId == id); }

    @Override public Dimension render(Graphics2D graphics)
    {
        expire(System.currentTimeMillis());
        if (!enabled || selected == null || selectedType == null || !locationEnabled.test(selectedType, selected) || client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null
            || client.getLocalPlayer().getWorldLocation() == null || selected.getPlane() != client.getPlane()
            || selected.distanceTo(client.getLocalPlayer().getWorldLocation()) > 12
            || System.currentTimeMillis() - lastEvidence > 120000) return null;
        ItemContainer inv = client.getItemContainer(InventoryID.INV);
        if (inv == null) return null;
        java.util.Map<Integer, Integer> carried = Holdings.inventory(inv.getItems(), id -> items.getItemComposition(id).getNote() != -1
            || items.getItemComposition(id).getPlaceholderTemplateId() != -1, items::canonicalize);
        FarmCrop crop = FarmCropCatalog.best(selectedType, client.getRealSkillLevel(Skill.FARMING), carried);
        int waterId = -1, compostId = -1;
        for (Item item : inv.getItems()) if (item != null && item.getQuantity() > 0) {
            if (isWater(item.getId())) waterId = item.getId();
            if (isCompost(item.getId())) compostId = item.getId();
        }
        List<PatchCareReminder.Kind> choices = PatchCareReminder.decide(true, true, patch, crop != null,
            waterId >= 0, compostId >= 0, PatchReminderKinds.waterable(selectedType), PatchReminderKinds.compostable(selectedType), water, compost);
        LocalPoint local = LocalPoint.fromWorld(client, selected);
        if (local == null) return null;
        Point canvas = Perspective.localToCanvas(client, local, selected.getPlane(), 40);
        if (canvas == null) return null;
        int x = canvas.getX() - choices.size() * 18;
        for (PatchCareReminder.Kind kind : choices) {
            int id = kind == PatchCareReminder.Kind.SEED ? crop.itemId : kind == PatchCareReminder.Kind.WATER ? waterId : compostId;
            java.awt.image.BufferedImage image = items.getImage(id);
            if (image != null) graphics.drawImage(image, x, canvas.getY() - 32, null);
            x += 36;
        }
        return null;
    }
}
