package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.*; import java.util.*;
/** Generates 100 swords and 100 armor sets (400 pieces) with original names, scaled by rarity. */
public final class ItemRegistry {
    private static final String[] ADJ = {"Ember","Frost","Gale","Umbral","Solar","Lunar","Verdant","Crimson","Azure","Gilded","Obsidian","Storm","Thorn","Ashen","Radiant","Hollow","Savage","Mystic","Iron-Bound","Primal"};
    private static final String[] BLADE = {"Blade","Saber","Cleaver","Edge","Fang"};
    private static final String[] SET = {"Guardian","Warden","Stalker","Sentinel","Vanguard"};
    private static final String[] ABIL = {"Lightning Strike","Ember Burst","Frost Nova","Shadow Step","Healing Wave","Gale Dash","Earthshatter","Soul Drain","Star Fall","Time Warp"};
    private static final Map<String, ItemDefinition> BY_ID = new LinkedHashMap<>();
    static Rarity rarityFor(int i) { return i < 20 ? Rarity.COMMON : i < 40 ? Rarity.UNCOMMON : i < 60 ? Rarity.RARE : i < 75 ? Rarity.EPIC : i < 88 ? Rarity.LEGENDARY : i < 96 ? Rarity.MYTHIC : Rarity.DIVINE; }
    static {
        for (int i = 0; i < 100; i++) {
            Rarity r = rarityFor(i); Map<Stat, Double> s = new EnumMap<>(Stat.class);
            s.put(Stat.DAMAGE, 20.0 + i * 4); s.put(Stat.STRENGTH, (double) i * 2);
            if (i >= 20) s.put(Stat.CRIT_CHANCE, (double) Math.min(100, 5 + i / 4)); if (i >= 20) s.put(Stat.CRIT_DAMAGE, 20.0 + i);
            if (i >= 60) s.put(Stat.FEROCITY, (double) (i - 55)); if (i >= 75) s.put(Stat.ABILITY_DAMAGE, (double) (i - 70));
            String name = ADJ[i % 20] + " " + BLADE[i / 20], id = String.format("sword_%03d", i);
            BY_ID.put(id, new ItemDefinition(id, name, r, "sword", s, i >= 40 ? ABIL[i % ABIL.length] : null, 5 + (i % 6) * 5));
        }
        String[] piece = {"Helmet","Chestplate","Leggings","Boots"}; double[] w = {0.8, 1.2, 1.0, 0.7};
        for (int i = 0; i < 100; i++) for (int k = 0; k < 4; k++) {
            Map<Stat, Double> s = new EnumMap<>(Stat.class);
            s.put(Stat.DEFENSE, Math.round((10 + i * 3) * w[k]) * 1.0); s.put(Stat.HEALTH, Math.round((15 + i * 4) * w[k]) * 1.0);
            if (i >= 30) s.put(Stat.INTELLIGENCE, (double) (i - 20) * (k == 0 ? 2 : 1)); if (i >= 50) s.put(Stat.SPEED, (double) (i / 20));
            String id = String.format("armor_%03d_%s", i, piece[k].toLowerCase());
            BY_ID.put(id, new ItemDefinition(id, ADJ[i % 20] + " " + SET[i / 20] + " " + piece[k], rarityFor(i), "armor", s, null, 0));
        }
    }
    public static Optional<ItemDefinition> get(String id) { return Optional.ofNullable(BY_ID.get(id)); }
    public static Collection<ItemDefinition> all() { return java.util.Collections.unmodifiableCollection(BY_ID.values()); }
    public static List<ItemDefinition> swords() { return BY_ID.values().stream().filter(d -> d.type().equals("sword")).toList(); }
}
