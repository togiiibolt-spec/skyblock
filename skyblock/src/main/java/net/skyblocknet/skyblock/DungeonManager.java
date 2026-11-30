package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** Starts and tracks dungeon runs. Each run gets its own far-away instance origin so runs never overlap. */
public final class DungeonManager {
    public enum StartResult { OK, LOCKED, NOT_LEADER, ALREADY_IN_RUN }
    public record Started(DungeonRun run, DungeonLayout layout, int ox, int oy, int oz) {}
    private final PartyService parties; private final QuestService quests; private final Map<UUID, Started> runOf = new HashMap<>(); private int next; public static final int BASE_X = -8000;
    public DungeonManager(PartyService p, QuestService q) { parties = p; quests = q; }
    public synchronized Optional<Started> runOf(UUID p) { return Optional.ofNullable(runOf.get(p)); }
    public static boolean unlocked(PlayerProfile p, int floor) { return floor == 1 || p.get("dungeon.cleared." + (floor - 1)) > 0; }
    public synchronized StartResult start(PlayerProfile leader, int floor, Map<UUID, PlayerProfile> online, long seed, Started[] out) {
        var party = parties.of(leader.uuid); List<UUID> members = party.isPresent() ? new ArrayList<>(party.get().members) : new ArrayList<>(List.of(leader.uuid));
        if (party.isPresent() && !party.get().leader.equals(leader.uuid)) return StartResult.NOT_LEADER;
        for (UUID m : members) { if (runOf.containsKey(m)) return StartResult.ALREADY_IN_RUN; PlayerProfile pm = online.get(m); if (pm == null || !unlocked(pm, floor)) return StartResult.LOCKED; }
        DungeonRun run = new DungeonRun(floor, members, seed); DungeonLayout layout = DungeonLayout.generate(floor, seed); Started s = new Started(run, layout, BASE_X, 100, next++ * 1000);
        for (UUID m : members) { runOf.put(m, s); quests.event(online.get(m), "DUNGEON", "enter", 1); } if (out != null && out.length > 0) out[0] = s; return StartResult.OK; }
    /** Finish a completed run: pay everyone once, unlock the next floor, free the players. */
    public synchronized boolean finish(Started s, Map<UUID, PlayerProfile> online, EconomyService eco) {
        if (s.run().state() != DungeonRun.State.COMPLETE) return false; s.run().payout(online, eco); for (UUID m : s.run().party) { PlayerProfile p = online.get(m); if (p != null && p.get("dungeon.cleared." + s.run().floor) == 0) p.add("dungeon.cleared." + s.run().floor, 1); runOf.remove(m); } return true; }
    public synchronized void abandon(UUID p) { runOf.remove(p); }
}
