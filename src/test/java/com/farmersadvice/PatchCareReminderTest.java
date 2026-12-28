package com.farmersadvice;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static com.farmersadvice.PatchCareReminder.*;

public class PatchCareReminderTest
{
    @Test public void unknownOrAmbiguousDoesNotDirectThePlayer()
    {
        assertEquals(Collections.emptyList(), decide(true, false, PatchState.EMPTY, true, true, true,
            true, true, CareState.NEEDED, CareState.NEEDED));
        assertEquals(Collections.emptyList(), decide(true, true, PatchState.UNKNOWN, true, true, true,
            true, true, CareState.NEEDED, CareState.NEEDED));
        assertEquals(Collections.emptyList(), decide(false, true, PatchState.EMPTY, true, true, true,
            true, true, CareState.NEEDED, CareState.NEEDED));
    }

    @Test public void remindersRespectStateInventoryAndCareEvidence()
    {
        assertEquals(Arrays.asList(Kind.SEED, Kind.COMPOST), decide(true, true, PatchState.EMPTY,
            true, true, true, true, true, CareState.UNKNOWN, CareState.NEEDED));
        assertEquals(Collections.singletonList(Kind.WATER), decide(true, true, PatchState.GROWING,
            true, true, true, true, true, CareState.NEEDED, CareState.DONE));
        assertEquals(Collections.emptyList(), decide(true, true, PatchState.GROWING,
            true, true, true, true, true, CareState.UNKNOWN, CareState.UNKNOWN));
        assertEquals(Collections.emptyList(), decide(true, true, PatchState.GROWING,
            true, false, false, true, true, CareState.NEEDED, CareState.NEEDED));
        assertEquals(Collections.emptyList(), decide(true, true, PatchState.GROWING,
            true, true, true, false, false, CareState.NEEDED, CareState.NEEDED));
    }
}
