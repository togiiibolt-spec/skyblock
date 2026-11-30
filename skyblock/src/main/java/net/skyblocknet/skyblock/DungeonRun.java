package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** One Catacombs run (floors 1-7). Rooms -> secrets -> boss -> rewards. Layout is seeded, so runs are reproducible/testable. */
public final class DungeonRun {
    public enum State { RUNNING, BOSS, COMPLETE, FAILED }
    public final int floor; public final List<UUID> party; private final Random rng; private State state = State.RUNNING;
    public final int totalRooms, totalSecrets; private int cleared, secrets; private long bossHp; private final Set<UUID> dead = new HashSet<>();
    public DungeonRun(int floor, List<UUID> party, long seed) {
        if (floor < 1 || floor > 7) throw new IllegalArgumentException("floor 1-7"); if (party.isEmpty() || party.size() > PartyService.MAX) throw new IllegalArgumentException("party size");
        this.floor = floor; this.party = List.copyOf(party); rng = new Random(seed); totalRooms = 6 + floor * 3; totalSecrets = 3 + floor; bossHp = 1000L * floor * floor; }
    public synchronized State state() { return state; }
    public synchronized boolean clearRoom() { if (state != State.RUNNING) return false; cleared++; if (cleared >= totalRooms) state = State.BOSS; return true; }
    public synchronized boolean findSecret() { if ((state != State.RUNNING && state != State.BOSS) || secrets >= totalSecrets) return false; secrets++; return true; }
    public synchronized boolean playerDied(UUID u) { if (!party.contains(u) || state == State.COMPLETE || state == State.FAILED) return false; dead.add(u); if (dead.size() == party.size()) state = State.FAILED; return true; }
    public synchronized long bossHp() { return bossHp; }
    public synchronized boolean hitBoss(long dmg) { if (state != State.BOSS || dmg <= 0) return false; bossHp = Math.max(0, bossHp - dmg); if (bossHp == 0) state = State.COMPLETE; return true; }
    public synchronized int score() { if (state != State.COMPLETE) return 0; return Math.max(0, Math.min(300, (int) (100.0 * cleared / totalRooms + 100.0 * secrets / totalSecrets + 100 - dead.size() * 20))); }
    public String rank() { int s = score(); return s >= 300 ? "S+" : s >= 270 ? "S" : s >= 230 ? "A" : s >= 160 ? "B" : s >= 100 ? "C" : "D"; }
    /** Pays dungeon XP + coins to every member who survived; call once after COMPLETE. */
    public synchronized boolean payout(Map<UUID, PlayerProfile> profiles, EconomyService eco) {
        if (state != State.COMPLETE) return false; state = State.COMPLETE; boolean paid = false;
        for (UUID u : party) { PlayerProfile p = profiles.get(u); if (p == null || p.get("dungeon.paid." + System.identityHashCode(this)) > 0) continue;
            p.add("dungeon.paid." + System.identityHashCode(this), 1); p.add("dungeon.xp", (long) floor * score() * 2); eco.grant(p, (long) floor * score() * 50, "dungeon loot"); p.add("item.dungeon_chest_f" + floor, 1); paid = true; }
        return paid; }
}
