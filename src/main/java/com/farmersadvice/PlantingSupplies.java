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
        return forCrop(crop, carried, inventorySeen, banked, bankSeen, 0, false, false);
    }

    static PlantingSupplies forCrop(FarmCrop crop, int carried, boolean inventorySeen, int banked, boolean bankSeen,
        int vaulted, boolean vaultSeen, boolean showVault)
    {
        String quantities = (inventorySeen ? carried + " in inventory" : "inventory not scanned") + " · "
            + (bankSeen ? banked + " in bank" : "bank not scanned")
            + (showVault ? " · " + (vaultSeen ? vaulted + " in seed vault" : "seed vault not scanned") : "");
        if (!inventorySeen)
            return new PlantingSupplies("Check inventory for " + crop.name, quantities,
                "Check your inventory before heading to the patch.", true);
        int missing = Math.max(0, crop.quantity - carried);
        if (missing > 0)
        {
            String source = bankSeen && banked >= missing ? "bank" : vaultSeen && vaulted >= missing ? "seed vault"
                : bankSeen && vaultSeen && banked + vaulted >= missing ? "bank and seed vault" : "";
            return new PlantingSupplies("Get " + crop.name + (source.isEmpty() ? "" : " from " + source), quantities,
                source.isEmpty() ? "Get " + missing + " more before heading to the patch."
                    : "Withdraw " + missing + " before heading to the patch.", true);
        }
        return new PlantingSupplies("Plant " + crop.name, quantities, "", false);
    }
}
