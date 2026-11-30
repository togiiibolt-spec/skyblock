package net.skyblocknet.skyblock;
public enum Skill {
    COMBAT, MINING, FARMING, FORAGING, FISHING, ENCHANTING, ALCHEMY, TAMING;
    public int maxLevel() { return (this == ENCHANTING || this == ALCHEMY || this == TAMING || this == FORAGING || this == FISHING) ? 50 : 60; }
    public String key() { return "skill." + name(); }
}
