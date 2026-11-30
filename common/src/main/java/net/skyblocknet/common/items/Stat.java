package net.skyblocknet.common.items;
public enum Stat {
    DAMAGE("Damage", false), STRENGTH("Strength", false), DEFENSE("Defense", false), HEALTH("Health", false),
    CRIT_CHANCE("Crit Chance", true), CRIT_DAMAGE("Crit Damage", true), SPEED("Speed", false),
    INTELLIGENCE("Intelligence", false), MAGIC_FIND("Magic Find", false), FEROCITY("Ferocity", false),
    ABILITY_DAMAGE("Ability Damage", true), MINING_SPEED("Mining Speed", false),
    MINING_FORTUNE("Mining Fortune", false), FARMING_FORTUNE("Farming Fortune", false),
    FISHING_SPEED("Fishing Speed", false);
    public final String label; public final boolean percent;
    Stat(String l, boolean p) { label = l; percent = p; }
}
