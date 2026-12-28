package com.farmersadvice;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class PatchReminderKindsTest
{
    @Test public void recognisesSpecificPatchNamesBeforeGenericTrees()
    {
        assertEquals(FarmType.ALLOTMENT, PatchReminderKinds.named("This is an allotment."));
        assertEquals(FarmType.FLOWER, PatchReminderKinds.named("This is a flower patch."));
        assertEquals(FarmType.HERB, PatchReminderKinds.named("This is a herb patch."));
        assertEquals(FarmType.FRUIT_TREE, PatchReminderKinds.named("This is a fruit tree patch."));
        assertEquals(FarmType.HARDWOOD_TREE, PatchReminderKinds.named("This is a hardwood tree patch."));
        assertEquals(FarmType.SPIRIT_TREE, PatchReminderKinds.named("This is a spirit tree patch."));
        assertEquals(FarmType.TREE, PatchReminderKinds.named("This is a tree patch."));
        assertNull(PatchReminderKinds.named("You have a patch of weeds."));
    }

    @Test public void onlyAppropriateTypesAskForWater()
    {
        assertTrue(PatchReminderKinds.waterable(FarmType.ALLOTMENT));
        assertTrue(PatchReminderKinds.waterable(FarmType.FLOWER));
        assertTrue(PatchReminderKinds.waterable(FarmType.HOPS));
        assertFalse(PatchReminderKinds.waterable(FarmType.HERB));
        assertFalse(PatchReminderKinds.waterable(FarmType.TREE));
    }

    @Test public void disabledAndAmbiguousBedsAreNotSelected()
    {
        Set<String> enabled = new HashSet<>();
        enabled.add("FARMING_GUILD_ALLOTMENT_N");
        assertFalse(PatchReminderKinds.enabledAt(FarmType.ALLOTMENT, 4922, 99, Collections.emptySet(), enabled));
        enabled.add("FARMING_GUILD_ALLOTMENT_S");
        assertTrue(PatchReminderKinds.enabledAt(FarmType.ALLOTMENT, 4922, 99, Collections.emptySet(), enabled));
        assertFalse(PatchReminderKinds.enabledAt(FarmType.ALLOTMENT, 4922, 44, Collections.emptySet(), enabled));
        assertFalse(PatchReminderKinds.enabledAt(FarmType.ALLOTMENT, 123, 99, Collections.emptySet(), enabled));
    }
}
