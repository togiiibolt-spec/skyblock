package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.Stat; import java.util.*;
public enum Reforge {
    NONE(false, false, Map.of()),
    SHARP(true, false, Map.of(Stat.CRIT_CHANCE, 2.0, Stat.CRIT_DAMAGE, 4.0)), SPICY(true, false, Map.of(Stat.DAMAGE, 2.0, Stat.CRIT_DAMAGE, 6.0, Stat.FEROCITY, 2.0)),
    FIERCE(true, true, Map.of(Stat.STRENGTH, 3.0, Stat.CRIT_DAMAGE, 3.0)), PURE(true, true, Map.of(Stat.STRENGTH, 2.0, Stat.CRIT_CHANCE, 1.0, Stat.CRIT_DAMAGE, 2.0)),
    STRONG(false, true, Map.of(Stat.STRENGTH, 4.0, Stat.DEFENSE, 4.0)), WISE(false, true, Map.of(Stat.INTELLIGENCE, 10.0, Stat.HEALTH, 5.0)),
    GODLY(true, true, Map.of(Stat.STRENGTH, 3.0, Stat.CRIT_DAMAGE, 3.0, Stat.INTELLIGENCE, 5.0)), RAPID(true, false, Map.of(Stat.CRIT_DAMAGE, 5.0, Stat.FEROCITY, 3.0)),
    PRECISE(true, false, Map.of(Stat.CRIT_CHANCE, 3.0, Stat.CRIT_DAMAGE, 3.0)), ANCIENT(true, true, Map.of(Stat.STRENGTH, 5.0, Stat.CRIT_DAMAGE, 5.0, Stat.HEALTH, 8.0));
    public final boolean weapon, armor; public final Map<Stat, Double> base;
    Reforge(boolean w, boolean a, Map<Stat, Double> b) { weapon = w; armor = a; base = b; }
}
