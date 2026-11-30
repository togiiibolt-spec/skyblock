package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** Two-player trade. Offers are escrowed immediately; any change resets both confirmations; completes atomically. */
public final class TradeSession {
    public enum State { OPEN, COMPLETED, CANCELLED }
    private final PlayerProfile a, b; private final EconomyService eco; private State state = State.OPEN;
    private final Map<UUID, Map<String, Long>> items = new HashMap<>(); private final Map<UUID, Long> coins = new HashMap<>(); private final Set<UUID> confirmed = new HashSet<>();
    public TradeSession(PlayerProfile a, PlayerProfile b, EconomyService eco) { this.a = a; this.b = b; this.eco = eco; }
    public synchronized State state() { return state; }
    private boolean part(PlayerProfile p) { return p == a || p == b; }
    public synchronized boolean addItem(PlayerProfile p, String item, long qty) {
        if (state != State.OPEN || !part(p) || !p.take("item." + item, qty)) return false;
        items.computeIfAbsent(p.uuid, k -> new HashMap<>()).merge(item, qty, Long::sum); confirmed.clear(); return true; }
    public synchronized boolean addCoins(PlayerProfile p, long amt) {
        if (state != State.OPEN || !part(p) || eco.charge(p, amt, "trade escrow") != EconomyService.Result.OK) return false;
        coins.merge(p.uuid, amt, Long::sum); confirmed.clear(); return true; }
    public synchronized Map<String, Long> offeredItems(PlayerProfile p) { return new HashMap<>(items.getOrDefault(p.uuid, Map.of())); }
    public synchronized long offeredCoins(PlayerProfile p) { return coins.getOrDefault(p.uuid, 0L); }
    /** Returns true when this confirm completed the trade. */
    public synchronized boolean confirm(PlayerProfile p) {
        if (state != State.OPEN || !part(p)) return false; confirmed.add(p.uuid);
        if (confirmed.size() < 2) return false;
        give(a, b); give(b, a); state = State.COMPLETED; items.clear(); coins.clear(); return true; }
    private void give(PlayerProfile from, PlayerProfile to) {
        items.getOrDefault(from.uuid, Map.of()).forEach((k, v) -> to.add("item." + k, v));
        long c = coins.getOrDefault(from.uuid, 0L); if (c > 0) eco.grant(to, c, "trade from " + from.name()); }
    /** Cancel (also call on disconnect): everything escrowed returns to its owner. */
    public synchronized void cancel() {
        if (state != State.OPEN) return; state = State.CANCELLED;
        for (PlayerProfile p : List.of(a, b)) { items.getOrDefault(p.uuid, Map.of()).forEach((k, v) -> p.add("item." + k, v));
            long c = coins.getOrDefault(p.uuid, 0L); if (c > 0) eco.grant(p, c, "trade refund"); }
        items.clear(); coins.clear(); }
}
