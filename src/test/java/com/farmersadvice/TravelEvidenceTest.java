package com.farmersadvice;

import org.junit.Test;
import static org.junit.Assert.*;

public class TravelEvidenceTest
{
    @Test public void switchingCharactersAndLogoutClearEverySource()
    {
        TravelEvidence evidence = new TravelEvidence();
        evidence.selectProfile("first");
        evidence.bank.put(1, 1); evidence.inventory.put(2, 1); evidence.worn.put(3, 1);
        evidence.selectProfile("first");
        assertEquals(1, evidence.bank.size());
        evidence.selectProfile("second");
        assertTrue(evidence.bank.isEmpty()); assertTrue(evidence.inventory.isEmpty()); assertTrue(evidence.worn.isEmpty());
        evidence.worn.put(4, 1);
        evidence.clear();
        evidence.selectProfile("first");
        assertTrue(evidence.worn.isEmpty());
    }
}
