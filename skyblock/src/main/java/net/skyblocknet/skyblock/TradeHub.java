package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class TradeHub {
    private final ProfileManager pm; private final EconomyService eco; private final Map<UUID, UUID> pending = new HashMap<>(); private final Map<UUID, TradeSession> sessions = new HashMap<>();
    public TradeHub(ProfileManager pm, EconomyService eco) { this.pm = pm; this.eco = eco; }
    public synchronized boolean request(UUID from, UUID to) { if (from.equals(to) || sessions.containsKey(from) || sessions.containsKey(to) || pm.get(to).isEmpty()) return false; pending.put(to, from); return true; }
    public synchronized Optional<UUID> pendingFor(UUID to) { return Optional.ofNullable(pending.get(to)); }
    public synchronized Optional<TradeSession> accept(UUID to) { UUID from = pending.remove(to); if (from == null || sessions.containsKey(from) || sessions.containsKey(to)) return Optional.empty();
        Optional<PlayerProfile> a = pm.get(from), b = pm.get(to); if (a.isEmpty() || b.isEmpty()) return Optional.empty(); TradeSession s = new TradeSession(a.get(), b.get(), eco); sessions.put(from, s); sessions.put(to, s); return Optional.of(s); }
    public synchronized void decline(UUID to) { pending.remove(to); }
    public synchronized Optional<TradeSession> session(UUID p) { return Optional.ofNullable(sessions.get(p)); }
    public synchronized UUID partner(UUID p, TradeSession s) { for (var e : sessions.entrySet()) if (e.getValue() == s && !e.getKey().equals(p)) return e.getKey(); return null; }
    /** Call on disconnect or cancel: refunds escrow and frees both players. */
    public synchronized void end(UUID p) { TradeSession s = sessions.get(p); pending.values().removeIf(v -> v.equals(p)); pending.remove(p); if (s == null) return; s.cancel(); sessions.values().removeIf(x -> x == s); }
    public synchronized void finished(TradeSession s) { sessions.values().removeIf(x -> x == s); }
}
