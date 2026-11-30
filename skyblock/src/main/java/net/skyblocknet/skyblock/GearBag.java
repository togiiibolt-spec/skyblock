package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** Concrete owned gear (with reforge/enchants) stored in the profile as strings. */
public final class GearBag {
    public static int add(PlayerProfile p, ItemInstance i) { synchronized (p) { int n = (int) p.get("gear.n"); p.putStr("gear." + n, i.serialize()); p.add("gear.n", 1); return n; } }
    public static Optional<ItemInstance> get(PlayerProfile p, int idx) { String s = p.getStr("gear." + idx); return (s == null || s.isEmpty()) ? Optional.empty() : ItemInstance.parse(s); }
    public static void save(PlayerProfile p, int idx, ItemInstance i) { p.putStr("gear." + idx, i.serialize()); }
    public static List<Integer> indices(PlayerProfile p) { List<Integer> l = new ArrayList<>(); int n = (int) p.get("gear.n"); for (int i = 0; i < n; i++) if (get(p, i).isPresent()) l.add(i); return l; }
}
