package com.farmersadvice;

final class FarmCrop
{
    final FarmType type;
    final String name;
    final int itemId, level, quantity;
    final double xpScore;
    FarmCrop(FarmType type, String name, int itemId, int level, int quantity, double xpScore)
    { this.type = type; this.name = name; this.itemId = itemId; this.level = level; this.quantity = quantity; this.xpScore = xpScore; }
}
