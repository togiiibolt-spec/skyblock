package net.skyblocknet.common.items;
import java.util.*;
/** Platform-independent item description. Platform layer turns this into an ItemStack/components. */
public record ItemDefinition(String id, String name, Rarity rarity, String type,
                             Map<Stat, Double> stats, String abilityName, int abilityCooldownSec) {
    public ItemDefinition { stats = Collections.unmodifiableMap(new EnumMap<>(stats)); }
    public List<String> lore() {
        List<String> l = new ArrayList<>();
        for (Stat s : Stat.values()) {
            Double v = stats.get(s); if (v == null) continue;
            String n = (v % 1 == 0) ? String.valueOf(v.longValue()) : String.valueOf(v);
            l.add("§7" + s.label + ": §c+" + n + (s.percent ? "%" : ""));
        }
        if (abilityName != null) { l.add(""); l.add("§6Ability: " + abilityName + " §e§lRIGHT CLICK");
            l.add("§8Cooldown: §a" + abilityCooldownSec + "s"); }
        l.add(""); l.add(rarity.display() + " " + type.toUpperCase());
        return l;
    }
    public String displayName() { return rarity.color + name; }
}
