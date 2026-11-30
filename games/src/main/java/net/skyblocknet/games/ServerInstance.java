package net.skyblocknet.games;
import java.util.*;
/** Server-instance abstraction. One process can host everything in dev; in production each instance is its own server behind a proxy (Velocity/BungeeCord). */
public record ServerInstance(String id, GameType type, String host, int port, int players, int max, boolean accepting, long lastHeartbeat) {
    public enum GameType { LOBBY, SKYBLOCK, PVP, BEDWARS, DUELS }
    public double load() { return max == 0 ? 1 : (double) players / max; }
    public static final class Registry {
        private final Map<String, ServerInstance> all = new LinkedHashMap<>(); public static final long TIMEOUT_MS = 15_000;
        public synchronized void heartbeat(ServerInstance i) { all.put(i.id(), i); }
        public synchronized Optional<ServerInstance> pick(GameType t, long now) { return all.values().stream().filter(i -> i.type() == t && i.accepting() && i.players() < i.max() && now - i.lastHeartbeat() < TIMEOUT_MS).min(Comparator.comparingDouble(ServerInstance::load).thenComparing(ServerInstance::id)); }
        /** Pick the FULLEST non-full instance (used for queues so games fill before new ones open). */
        public synchronized Optional<ServerInstance> pickFill(GameType t, long now) { return all.values().stream().filter(i -> i.type() == t && i.accepting() && i.players() < i.max() && now - i.lastHeartbeat() < TIMEOUT_MS).max(Comparator.comparingDouble(ServerInstance::load).thenComparing(ServerInstance::id)); }
        public synchronized void remove(String id) { all.remove(id); }
        /** Proxy plugin message payload, e.g. "CONNECT bedwars-2". */
        public static String connectMessage(ServerInstance i) { return "CONNECT " + i.id(); }
    }
}
