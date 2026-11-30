package net.skyblocknet.games;
import java.util.*;
/** Matchmaking queues. A player is in at most one queue. A match starts when a queue fills, or (via tick) when the minimum is met and the wait elapsed. */
public final class QueueService {
    public record Mode(String id, String display, int teamSize, int teams) { public int size() { return teamSize * teams; } }
    public record Match(String modeId, List<UUID> players) {}
    public static final List<Mode> DEFAULT_MODES = List.of(new Mode("bedwars_solo", "BedWars Solo", 1, 8), new Mode("bedwars_doubles", "BedWars Doubles", 2, 8),
        new Mode("bedwars_3v3", "BedWars 3v3v3v3", 3, 4), new Mode("bedwars_4v4", "BedWars 4v4", 4, 2), new Mode("duels_classic", "Duels Classic", 1, 2),
        new Mode("duels_nodebuff", "Duels NoDebuff", 1, 2), new Mode("duels_sumo", "Duels Sumo", 1, 2), new Mode("duels_boxing", "Duels Boxing", 1, 2));
    private final Map<String, Mode> modes = new LinkedHashMap<>(); private final Map<String, List<UUID>> waiting = new HashMap<>(); private final Map<UUID, String> in = new HashMap<>(); private final Map<String, Long> since = new HashMap<>();
    public QueueService(List<Mode> ms) { for (Mode m : ms) modes.put(m.id(), m); }
    public synchronized Optional<Match> join(String modeId, UUID p, long now) {
        Mode m = modes.get(modeId); if (m == null) return Optional.empty(); leave(p);
        List<UUID> l = waiting.computeIfAbsent(modeId, k -> new ArrayList<>()); l.add(p); in.put(p, modeId); since.putIfAbsent(modeId, now);
        if (l.size() >= m.size()) return Optional.of(start(m)); return Optional.empty(); }
    private Match start(Mode m) { List<UUID> l = waiting.get(m.id()); List<UUID> players = new ArrayList<>(l.subList(0, Math.min(m.size(), l.size()))); l.removeAll(players); players.forEach(in::remove); if (l.isEmpty()) since.remove(m.id()); return new Match(m.id(), players); }
    public synchronized boolean leave(UUID p) { String q = in.remove(p); if (q == null) return false; List<UUID> l = waiting.get(q); l.remove(p); if (l.isEmpty()) since.remove(q); return true; }
    public synchronized Optional<String> queueOf(UUID p) { return Optional.ofNullable(in.get(p)); }
    public synchronized int waiting(String modeId) { return waiting.getOrDefault(modeId, List.of()).size(); }
    /** Rough ETA in seconds, shown as "Estimated time: Xs". */
    public synchronized int estimateSeconds(String modeId) { Mode m = modes.get(modeId); return m == null ? 0 : Math.max(0, m.size() - waiting(modeId)) * 5; }
    /** Starts queues that waited long enough with at least minPlayers (teams may be uneven). Call about once a second. */
    public synchronized List<Match> tick(long now, long minWaitMs, int minPlayers) { List<Match> out = new ArrayList<>();
        for (Mode m : modes.values()) { Long s = since.get(m.id()); if (s != null && waiting(m.id()) >= minPlayers && now - s >= minWaitMs) out.add(start(m)); } return out; }
    public Collection<Mode> modes() { return modes.values(); }
}
