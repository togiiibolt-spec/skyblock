package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class MinionStore {
    public enum Result { OK, LIMIT, LOCKED, NOT_FOUND, MAX_TIER, INSUFFICIENT }
    private final Map<UUID, List<Minion>> byOwner = new HashMap<>();
    public static int maxMinions(int islandSizeLevel) { return 5 + 3 * islandSizeLevel; }
    public static long upgradeCost(int fromTier) { return 2000L * fromTier * fromTier; }
    public synchronized List<Minion> of(UUID o) { return new ArrayList<>(byOwner.getOrDefault(o, List.of())); }
    public synchronized Result place(PlayerProfile p, MinionType t, int islandSizeLevel, long now) {
        List<Minion> l = byOwner.computeIfAbsent(p.uuid, k -> new ArrayList<>()); if (l.size() >= maxMinions(islandSizeLevel)) return Result.LIMIT;
        l.add(new Minion(t, now)); return Result.OK; }
    /** Brings the minion up to date (offline production), moves its storage into the player's stash and collections. */
    public synchronized long collect(PlayerProfile p, int index, long now) {
        List<Minion> l = byOwner.getOrDefault(p.uuid, List.of()); if (index < 0 || index >= l.size()) return -1;
        Minion m = l.get(index); m.update(now); long n = m.takeAll(); if (n > 0) { p.add("item." + m.type.item(), n); Collections.add(p, m.type.item(), n); }
        net.skyblocknet.skyblock.Skill sk = m.type.skill(); p.add("minion.collected", n); return n; }
    public synchronized Result upgrade(PlayerProfile p, int index, EconomyService eco, long now) {
        List<Minion> l = byOwner.getOrDefault(p.uuid, List.of()); if (index < 0 || index >= l.size()) return Result.NOT_FOUND; Minion m = l.get(index);
        if (m.tier() >= Minion.MAX_TIER) return Result.MAX_TIER; if (m.tier() >= Collections.maxMinionTier(p, m.type.item())) return Result.LOCKED;
        if (eco.charge(p, upgradeCost(m.tier()), "minion upgrade") != EconomyService.Result.OK) return Result.INSUFFICIENT; m.update(now); m.upgrade(99); return Result.OK; }
    public synchronized Result remove(PlayerProfile p, int index, long now) {
        List<Minion> l = byOwner.getOrDefault(p.uuid, List.of()); if (index < 0 || index >= l.size()) return Result.NOT_FOUND; collect(p, index, now); l.remove(index); return Result.OK; }
    synchronized List<String> dump() { List<String> o = new ArrayList<>(); byOwner.forEach((u, l) -> l.forEach(m -> o.add("M|" + u + "|" + m.serialize()))); return o; }
    synchronized void restore(List<String> lines) { byOwner.clear(); for (String s : lines) if (s.startsWith("M|")) { String[] p = s.split("\\|", 3); byOwner.computeIfAbsent(UUID.fromString(p[1]), k -> new ArrayList<>()).add(Minion.parse(p[2])); } }
}
