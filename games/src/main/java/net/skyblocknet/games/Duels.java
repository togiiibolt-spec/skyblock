package net.skyblocknet.games;
import java.util.*;
/** Elo ratings, rating-window matchmaking (window widens with wait time) and best-of-N duel matches. */
public final class Duels {
    public static final int START = 1000, K = 32; private final Map<UUID, Integer> rating = new HashMap<>(); private final Map<UUID, Long> queued = new LinkedHashMap<>();
    public synchronized int rating(UUID u) { return rating.getOrDefault(u, START); }
    public static double expected(int ra, int rb) { return 1.0 / (1 + Math.pow(10, (rb - ra) / 400.0)); }
    public synchronized void result(UUID winner, UUID loser) { int rw = rating(winner), rl = rating(loser); int dw = (int) Math.round(K * (1 - expected(rw, rl))); rating.put(winner, rw + dw); rating.put(loser, Math.max(0, rl - dw)); }
    public synchronized void join(UUID u, long now) { queued.putIfAbsent(u, now); } public synchronized void leave(UUID u) { queued.remove(u); }
    public synchronized int waiting() { return queued.size(); }
    /** Window = 100 + 10 per second waited (per player); a pair matches when each is inside the other's window. */
    public synchronized Optional<UUID[]> findMatch(long now) { List<UUID> l = new ArrayList<>(queued.keySet());
        for (int i = 0; i < l.size(); i++) for (int j = i + 1; j < l.size(); j++) { UUID a = l.get(i), b = l.get(j); int diff = Math.abs(rating(a) - rating(b));
            long wa = 100 + (now - queued.get(a)) / 100, wb = 100 + (now - queued.get(b)) / 100; if (diff <= wa && diff <= wb) { queued.remove(a); queued.remove(b); return Optional.of(new UUID[]{a, b}); } } return Optional.empty(); }
    public static final class Match { public final UUID a, b; private final int toWin; private int sa, sb; private UUID winner;
        public Match(UUID a, UUID b, int bestOf) { this.a = a; this.b = b; toWin = bestOf / 2 + 1; }
        public synchronized boolean roundWon(UUID w) { if (winner != null || (!w.equals(a) && !w.equals(b))) return false; if (w.equals(a)) sa++; else sb++; if (sa >= toWin) winner = a; else if (sb >= toWin) winner = b; return true; }
        public synchronized Optional<UUID> winner() { return Optional.ofNullable(winner); } public synchronized String score() { return sa + "-" + sb; } }
}
