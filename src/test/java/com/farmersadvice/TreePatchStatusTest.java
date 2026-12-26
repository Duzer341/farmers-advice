package com.farmersadvice;

import org.junit.Test;
import static org.junit.Assert.*;

public class TreePatchStatusTest
{
    private static final long NOW = 1_700_000_000L;

    @Test public void interpretsRegularTreeObservations()
    {
        assertEquals(TreePatchStatus.State.UNKNOWN, TreePatchStatus.read(null, NOW, true).state);
        assertEquals(TreePatchStatus.State.WEEDS, TreePatchStatus.read("1:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.EMPTY, TreePatchStatus.read("3:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.WEEDS, TreePatchStatus.read("7:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.GROWING, TreePatchStatus.read("8:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.READY, TreePatchStatus.read("12:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.CHECKED, TreePatchStatus.read("13:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.DISEASED, TreePatchStatus.read("73:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.DEAD, TreePatchStatus.read("137:" + NOW, NOW, true).state);
        assertEquals("Maple", TreePatchStatus.read("32:" + NOW, NOW, true).crop);
        assertEquals("Willow", TreePatchStatus.read("192:" + NOW, NOW, true).crop);
    }

    @Test public void estimateIsExplicitlyUnconfirmedAndBasedOnLastObservation()
    {
        TreePatchStatus growing = TreePatchStatus.read("11:" + NOW, NOW, true);
        assertEquals(NOW + 40 * 60, growing.estimateAt);
        assertEquals(TreePatchStatus.State.GROWING, growing.state);
        TreePatchStatus due = TreePatchStatus.read("11:" + NOW, NOW + 40 * 60, true);
        assertEquals(TreePatchStatus.State.MAY_BE_READY, due.state);
        assertTrue(due.display(NOW + 40 * 60).contains("may be ready"));
        assertEquals(TreePatchStatus.State.GROWING, TreePatchStatus.read("11:" + NOW, NOW + 5000, false).state);
        TreePatchStatus refreshed = TreePatchStatus.read("11:" + (NOW + 300), NOW + 300, true, growing);
        assertEquals(growing.estimateAt, refreshed.estimateAt);
        assertEquals(NOW + 300, refreshed.observedAt);
    }

    @Test public void malformedOrUnrecognizedObservationsStayUnknown()
    {
        assertEquals(TreePatchStatus.State.UNKNOWN, TreePatchStatus.read("8:0", NOW, true).state);
        assertEquals(TreePatchStatus.State.UNKNOWN, TreePatchStatus.read("8:oops", NOW, true).state);
        assertEquals(TreePatchStatus.State.UNKNOWN, TreePatchStatus.read("76:" + NOW, NOW, true).state);
        assertEquals(TreePatchStatus.State.UNKNOWN, TreePatchStatus.read("8:" + (NOW + 60), NOW, true).state);
    }
}
