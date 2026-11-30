package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** Offline-safe payout box: coins/items owed to players (sold auctions, filled bazaar orders). Claimed via GUI. */
public final class Claims {
    private final Map<UUID, Long> coins = new HashMap<>(); private final Map<UUID, Map<String, Long>> items = new HashMap<>();
    public synchronized void addCoins(UUID u, long c) { if (c > 0) coins.merge(u, c, Long::sum); }
    public synchronized void addItem(UUID u, String item, long q) { if (q > 0) items.computeIfAbsent(u, k -> new HashMap<>()).merge(item, q, Long::sum); }
    public synchronized long pendingCoins(UUID u) { return coins.getOrDefault(u, 0L); }
    public synchronized Map<String, Long> pendingItems(UUID u) { return new HashMap<>(items.getOrDefault(u, Map.of())); }
    /** Moves everything owed into the profile. Removal and credit happen under one lock, so a claim cannot be repeated. */
    public synchronized long claim(PlayerProfile p, EconomyService eco) {
        long c = coins.getOrDefault(p.uuid, 0L);
        if (c > 0 && eco.grant(p, c, "claim") == EconomyService.Result.OK) coins.remove(p.uuid); else c = 0;
        Map<String, Long> it = items.remove(p.uuid);
        if (it != null) it.forEach((k, v) -> p.add("item." + k, v));
        return c;
    }
    synchronized List<String> dump() { List<String> o = new ArrayList<>(); coins.forEach((u, c) -> o.add("C|" + u + "|" + c)); items.forEach((u, m) -> m.forEach((k, v) -> o.add("I|" + u + "|" + k + "|" + v))); return o; }
    synchronized void restore(List<String> lines) { coins.clear(); items.clear(); for (String s : lines) { String[] p = s.split("\\|");
        if (p[0].equals("C")) coins.put(UUID.fromString(p[1]), Long.parseLong(p[2])); else if (p[0].equals("I")) items.computeIfAbsent(UUID.fromString(p[1]), k -> new HashMap<>()).put(p[2], Long.parseLong(p[3])); } }
}
