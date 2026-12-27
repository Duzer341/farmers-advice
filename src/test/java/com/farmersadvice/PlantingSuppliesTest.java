package com.farmersadvice;

import org.junit.Test;
import static org.junit.Assert.*;

public class PlantingSuppliesTest
{
    private final FarmCrop crop = new FarmCrop(FarmType.ALLOTMENT, "Potato seed", 1, 1, 3, 10);

    @Test public void tellsPlayerToWithdrawOnlyTheMissingQuantity()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 1, true, 10, true);
        assertEquals("Get Potato seed from bank", result.action);
        assertEquals("1 in inventory · 10 in bank", result.quantities);
        assertEquals("Withdraw 2 before heading to the patch.", result.instruction);
        assertTrue(result.needsAttention);
    }

    @Test public void advisesPlantingOnceEnoughIsCarried()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 3, true, 0, true);
        assertEquals("Plant Potato seed", result.action);
        assertEquals("", result.instruction);
        assertFalse(result.needsAttention);
    }

    @Test public void doesNotAssumeAnUnscannedInventoryIsEmpty()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 0, false, 10, true);
        assertEquals("Check inventory for Potato seed", result.action);
        assertTrue(result.quantities.contains("inventory not scanned"));
        assertTrue(result.needsAttention);
    }

    @Test public void doesNotClaimUnknownBankHasTheMissingSeeds()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 1, true, 0, false);
        assertEquals("Get Potato seed", result.action);
        assertEquals("Get 2 more before heading to the patch.", result.instruction);
        assertTrue(result.quantities.contains("bank not scanned"));
    }
    @Test public void identifiesSeedVaultAsSource()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 1, true, 0, true, 8, true, true);
        assertEquals("Get Potato seed from seed vault", result.action);
        assertTrue(result.quantities.contains("8 in seed vault"));
    }

    @Test public void identifiesBothSourcesWhenNeededAndDoesNotClaimAnUnscannedVaultIsEmpty()
    {
        PlantingSupplies result = PlantingSupplies.forCrop(crop, 0, true, 1, true, 2, true, true);
        assertEquals("Get Potato seed from bank and seed vault", result.action);
        PlantingSupplies unknown = PlantingSupplies.forCrop(crop, 0, true, 1, true, 0, false, true);
        assertEquals("Get Potato seed", unknown.action);
        assertTrue(unknown.quantities.contains("seed vault not scanned"));
    }
}
