package net.skyblocknet.common.items;
public enum Rarity {
    COMMON("§f"), UNCOMMON("§a"), RARE("§9"), EPIC("§5"), LEGENDARY("§6"), MYTHIC("§d"), DIVINE("§b");
    public final String color;
    Rarity(String c) { color = c; }
    public String display() { return color + "§l" + name(); }
}
