package com.farmersadvice;

/** Describes what the player needs to carry for the primary patch. */
final class PlantingSupplies
{
    final String action;
    final String quantities;
    final String instruction;
    final boolean needsAttention;

    private PlantingSupplies(String action, String quantities, String instruction, boolean needsAttention)
    {
        this.action = action;
        this.quantities = quantities;
        this.instruction = instruction;
        this.needsAttention = needsAttention;
    }

    static PlantingSupplies forCrop(FarmCrop crop, int carried, boolean inventorySeen, int banked, boolean bankSeen)
    {
        String quantities = (inventorySeen ? carried + " in inventory" : "inventory not scanned") + " · "
            + (bankSeen ? banked + " in bank" : "bank not scanned");
        if (!inventorySeen)
            return new PlantingSupplies("Check inventory for " + crop.name, quantities,
                "Check your inventory before heading to the patch.", true);
        int missing = Math.max(0, crop.quantity - carried);
        if (missing > 0)
            return new PlantingSupplies("Get " + crop.name + (bankSeen && banked >= missing ? " from bank" : ""), quantities,
                bankSeen && banked >= missing ? "Withdraw " + missing + " before heading to the patch."
                    : "Get " + missing + " more before heading to the patch.", true);
        return new PlantingSupplies("Plant " + crop.name, quantities, "", false);
    }
}
