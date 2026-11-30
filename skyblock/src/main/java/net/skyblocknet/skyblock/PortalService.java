package net.skyblocknet.skyblock;
import java.util.*;
/** Detects a player walking into a gate and says where they go. "island" is virtual: the caller routes it to IslandActions. */
public final class PortalService {
    public record Destination(String areaId, double x, double y, double z) {}
    public static final long COOLDOWN_MS = 3000; private final List<MapPlan.Gate> gates = new ArrayList<>(); private final Map<UUID, Long> cooldown = new HashMap<>();
    public PortalService() { for (MapPlan.Area a : MapPlan.areas()) gates.addAll(MapPlan.gates(a)); }
    public List<MapPlan.Gate> gates() { return java.util.Collections.unmodifiableList(gates); }
    public synchronized Optional<Destination> check(UUID p, double x, double y, double z, long now) {
        if (cooldown.getOrDefault(p, 0L) > now) return Optional.empty();
        for (MapPlan.Gate g : gates) if (g.contains(x, y, z)) { cooldown.put(p, now + COOLDOWN_MS);
            if (g.to().equals("island")) return Optional.of(new Destination("island", 0, 0, 0));
            double[] s = MapPlan.spawn(MapPlan.area(g.to()).orElseThrow()); return Optional.of(new Destination(g.to(), s[0], s[1], s[2])); }
        return Optional.empty(); }
    public synchronized void forget(UUID p) { cooldown.remove(p); }
    /** Areas reachable by walking through gates from `from`. */
    public Set<String> reachable(String from) { Set<String> seen = new LinkedHashSet<>(); Deque<String> q = new ArrayDeque<>(List.of(from));
        while (!q.isEmpty()) { String c = q.poll(); if (!seen.add(c)) continue; for (MapPlan.Gate g : gates) if (g.from().equals(c)) q.add(g.to()); } return seen; }
}
