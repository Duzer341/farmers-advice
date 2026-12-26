package com.farmersadvice;

import com.farmersadvice.tracking.PatchImplementation;

enum FarmType
{
    TREE("Tree", PatchImplementation.TREE), HERB("Herb", PatchImplementation.HERB),
    ALLOTMENT("Allotment", PatchImplementation.ALLOTMENT), FLOWER("Flower", PatchImplementation.FLOWER),
    FRUIT_TREE("Fruit tree", PatchImplementation.FRUIT_TREE), HARDWOOD_TREE("Hardwood tree", PatchImplementation.HARDWOOD_TREE),
    HOPS("Hops", PatchImplementation.HOPS), BUSH("Bush", PatchImplementation.BUSH),
    CACTUS("Cactus", PatchImplementation.CACTUS), MUSHROOM("Mushroom", PatchImplementation.MUSHROOM),
    BELLADONNA("Belladonna", PatchImplementation.BELLADONNA), CALQUAT("Calquat", PatchImplementation.CALQUAT),
    SPIRIT_TREE("Spirit tree", PatchImplementation.SPIRIT_TREE), SEAWEED("Seaweed", PatchImplementation.SEAWEED),
    GRAPES("Grapevine", PatchImplementation.GRAPES), CELASTRUS("Celastrus", PatchImplementation.CELASTRUS),
    REDWOOD("Redwood", PatchImplementation.REDWOOD), HESPORI("Hespori", PatchImplementation.HESPORI),
    ANIMA("Anima", PatchImplementation.ANIMA), CRYSTAL_TREE("Crystal tree", PatchImplementation.CRYSTAL_TREE),
    CORAL("Coral", PatchImplementation.CORAL);
    final String label;
    final PatchImplementation implementation;
    FarmType(String label, PatchImplementation implementation) { this.label = label; this.implementation = implementation; }
    @Override public String toString() { return label; }
}
