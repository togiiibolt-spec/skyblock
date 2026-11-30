package net.skyblocknet.games;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class PvpService {
    public enum Arena { CLASSIC("Classic", "kills"), NODEBUFF("NoDebuff", "kills"), BOXING("Boxing", "first to 100 hits"), SUMO("Sumo", "knock off the platform"), BUILD("Build", "kills"), FFA("FFA", "kills"), DUELS("Duels", "1v1");
        public final String label, rule; Arena(String l, String r) { label = l; rule = r; } }
    public static final long TAG_MS = 15_000; private final EconomyService eco; private final Map<UUID, Long> tagUntil = new HashMap<>(), lastAttacker = new HashMap<>();
    public PvpService(EconomyService e) { eco = e; }
    public synchronized void tag(UUID a, UUID b, long now) { tagUntil.put(a, now + TAG_MS); tagUntil.put(b, now + TAG_MS); lastAttacker.put(b, now); }
    public synchronized boolean tagged(UUID p, long now) { return tagUntil.getOrDefault(p, 0L) > now; }
    /** Logging out while tagged counts as a death (prevents combat logging). Returns true if the logout should be punished. */
    public synchronized boolean logout(UUID p, long now) { boolean t = tagged(p, now); tagUntil.remove(p); return t; }
    public synchronized long killReward(int streak) { return 50 + Math.min(streak, 10) * 10L; }
    public synchronized long onKill(PlayerProfile killer, PlayerProfile victim, long now) {
        if (killer.uuid.equals(victim.uuid)) return 0; killer.add("pvp.kills", 1); victim.add("pvp.deaths", 1); long streak = killer.add("pvp.streak", 1); synchronized (victim) { victim.take("pvp.streak", victim.get("pvp.streak")); }
        if (streak > killer.get("pvp.best")) { killer.take("pvp.best", killer.get("pvp.best")); killer.add("pvp.best", streak); }
        long reward = killReward((int) streak); eco.grant(killer, reward, "pvp kill"); tagUntil.remove(victim.uuid); tagUntil.remove(killer.uuid); return reward; }
    public static List<PlayerProfile> leaderboard(Collection<PlayerProfile> all, int n) { return all.stream().sorted(Comparator.comparingLong((PlayerProfile p) -> -p.get("pvp.kills")).thenComparing(PlayerProfile::name)).limit(n).toList(); }
    public static double kdr(PlayerProfile p) { long d = p.get("pvp.deaths"); return d == 0 ? p.get("pvp.kills") : (double) p.get("pvp.kills") / d; }
}
