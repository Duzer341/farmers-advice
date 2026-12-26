package com.farmersadvice;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class AdviceUiTest
{
    @Test public void xpDisplaysWholeNumbersWithGrouping()
    {
        assertEquals("3,448 XP", AdviceUi.xp(3448.4));
        assertEquals("1,482 XP", AdviceUi.xp(1481.5));
        assertEquals("57 XP", AdviceUi.xp(57));
    }
}
