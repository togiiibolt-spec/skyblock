package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.*; import java.util.*;
/** A concrete owned item: definition + reforge + enchants. serialize()/parse() make it storable as a string. */
public final class ItemInstance {
    public final ItemDefinition def; public Reforge reforge = Reforge.NONE; public final Map<Enchant, Integer> enchants = new EnumMap<>(Enchant.class);
    public ItemInstance(ItemDefinition d) { def = d; }
    public Map<Stat, Double> stats() {
        Map<Stat, Double> m = new EnumMap<>(Stat.class); m.putAll(def.stats()); double scale = 1 + def.rarity().ordinal() * 0.5;
        reforge.base.forEach((s, v) -> m.merge(s, v * scale, Double::sum));
        enchants.forEach((e, l) -> { if (e.stat != null) m.merge(e.stat, e.perLevel * l, Double::sum); });
        return m; }
    public List<String> lore() { List<String> l = new ArrayList<>();
        for (Stat s : Stat.values()) { Double v = stats().get(s); if (v != null) l.add("§7" + s.label + ": §c+" + (v % 1 == 0 ? String.valueOf(v.longValue()) : String.format("%.1f", v)) + (s.percent ? "%" : "")); }
        if (!enchants.isEmpty()) { l.add(""); StringBuilder sb = new StringBuilder("§9"); enchants.forEach((e, lv) -> sb.append(e.label).append(' ').append(lv).append(", ")); l.add(sb.substring(0, sb.length() - 2)); }
        if (def.abilityName() != null) { l.add(""); l.add("§6Ability: " + def.abilityName() + " §e§lRIGHT CLICK"); l.add("§8Cooldown: §a" + def.abilityCooldownSec() + "s"); }
        l.add(""); l.add(def.rarity().display() + " " + def.type().toUpperCase()); return l; }
    public String displayName() { return def.rarity().color + (reforge == Reforge.NONE ? "" : reforge.name().charAt(0) + reforge.name().substring(1).toLowerCase() + " ") + def.name(); }
    public String serialize() { StringBuilder sb = new StringBuilder(def.id()).append(';').append(reforge.name()).append(';'); enchants.forEach((e, l) -> sb.append(e.name()).append(':').append(l).append(',')); return sb.toString(); }
    public static Optional<ItemInstance> parse(String s) {
        try { String[] p = s.split(";", -1); ItemInstance i = new ItemInstance(ItemRegistry.get(p[0]).orElseThrow()); i.reforge = Reforge.valueOf(p[1]);
            for (String e : p[2].split(",")) if (!e.isEmpty()) { String[] kv = e.split(":"); i.enchants.put(Enchant.valueOf(kv[0]), Integer.parseInt(kv[1])); } return Optional.of(i);
        } catch (Exception e) { return Optional.empty(); } }
}
