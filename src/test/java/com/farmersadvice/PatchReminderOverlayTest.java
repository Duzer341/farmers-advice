package com.farmersadvice;

import java.lang.reflect.Field;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.game.ItemManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PatchReminderOverlayTest
{
    private static void set(Object object, String name, Object value) throws Exception
    { Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); f.set(object, value); }
    private static Object get(Object object, String name) throws Exception
    { Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object); }

    @Test public void inspectionRequiresPendingSelectionAndExpires() throws Exception
    {
        PatchReminderOverlay reminder = new PatchReminderOverlay(mock(Client.class), mock(ItemManager.class));
        reminder.setEnabled(true);
        String untreated = "This is a flower patch. The soil has not been treated. The patch has limpwurt growing in it and is at state 2/5.";
        reminder.message(untreated, 100);
        assertNull(get(reminder, "selected"));
        WorldPoint flower = new WorldPoint(1266, 3730, 0);
        set(reminder, "pendingInspect", flower); set(reminder, "pendingType", FarmType.FLOWER); set(reminder, "pendingUntil", 200L);
        reminder.message(untreated, 201);
        assertNull(get(reminder, "selected"));
        set(reminder, "pendingInspect", flower); set(reminder, "pendingType", FarmType.FLOWER); set(reminder, "pendingUntil", 300L);
        reminder.message(untreated, 250);
        assertEquals(flower, get(reminder, "selected"));
        assertEquals(PatchCareReminder.PatchState.GROWING, get(reminder, "patch"));
        assertEquals(PatchCareReminder.CareState.NEEDED, get(reminder, "compost"));
        assertEquals(PatchCareReminder.CareState.UNKNOWN, get(reminder, "water"));
        reminder.setEnabled(false);
        assertNull(get(reminder, "selected"));
    }

    @Test public void careMessagesNeedRecentMatchingAction() throws Exception
    {
        PatchReminderOverlay reminder = new PatchReminderOverlay(mock(Client.class), mock(ItemManager.class));
        reminder.setEnabled(true);
        set(reminder, "selected", new WorldPoint(1266, 3730, 0));
        set(reminder, "selectedType", FarmType.FLOWER);
        set(reminder, "compost", PatchCareReminder.CareState.NEEDED);
        reminder.message("You treat the flower patch with compost.", 100);
        assertEquals(PatchCareReminder.CareState.NEEDED, get(reminder, "compost"));
        set(reminder, "pendingCare", "compost"); set(reminder, "pendingUntil", 200L);
        reminder.message("You treat the flower patch with compost.", 201);
        assertEquals(PatchCareReminder.CareState.NEEDED, get(reminder, "compost"));
        set(reminder, "pendingCare", "compost"); set(reminder, "pendingUntil", 300L);
        reminder.message("You treat the flower patch with compost.", 250);
        assertEquals(PatchCareReminder.CareState.DONE, get(reminder, "compost"));
        set(reminder, "pendingCare", "seed"); set(reminder, "pendingUntil", 400L);
        reminder.message("You plant a limpwurt seed in the flower patch.", 300);
        assertEquals(PatchCareReminder.CareState.NEEDED, get(reminder, "water"));
        assertEquals(PatchCareReminder.PatchState.GROWING, get(reminder, "patch"));
    }
}
