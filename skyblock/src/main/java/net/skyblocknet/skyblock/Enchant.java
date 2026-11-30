package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.Stat;
public enum Enchant {
    SHARPNESS("Sharpness", 7, Stat.DAMAGE, 5, true, false, false, 500), CRITICAL("Critical", 7, Stat.CRIT_DAMAGE, 10, true, false, false, 600),
    FIRST_STRIKE("First Strike", 5, Stat.DAMAGE, 3, true, false, false, 400), LETHALITY("Lethality", 6, Stat.CRIT_CHANCE, 1, true, false, false, 500),
    LIFE_STEAL("Life Steal", 5, Stat.HEALTH, 2, true, false, false, 450), LOOTING("Looting", 5, Stat.MAGIC_FIND, 3, true, false, false, 450),
    LUCK("Luck", 7, Stat.MAGIC_FIND, 2, true, false, false, 400), PROTECTION("Protection", 7, Stat.DEFENSE, 5, false, true, false, 500),
    GROWTH("Growth", 7, Stat.HEALTH, 15, false, true, false, 500), FIERCE("Fierce", 5, Stat.FEROCITY, 1, true, false, false, 600),
    COMPACT("Compact", 7, null, 0, false, false, true, 300), EFFICIENCY("Efficiency", 7, Stat.MINING_SPEED, 10, false, false, true, 400),
    FORTUNE("Fortune", 4, Stat.MINING_FORTUNE, 10, false, false, true, 700), SMELTING_TOUCH("Smelting Touch", 1, null, 0, false, false, true, 800),
    TELEKINESIS("Telekinesis", 1, null, 0, true, false, true, 800),
    // custom
    ABYSSAL_EDGE("Abyssal Edge", 5, Stat.ABILITY_DAMAGE, 4, true, false, false, 900), STORMCALLER("Stormcaller", 5, Stat.STRENGTH, 6, true, false, false, 900);
    public final String label; public final int max; public final Stat stat; public final double perLevel; public final boolean weapon, armor, tool; public final long costPerLevel;
    Enchant(String l, int m, Stat s, double p, boolean w, boolean a, boolean t, long c) { label = l; max = m; stat = s; perLevel = p; weapon = w; armor = a; tool = t; costPerLevel = c; }
    public boolean appliesTo(String type) { return switch (type) { case "sword" -> weapon; case "armor" -> armor; default -> tool; }; }
}
