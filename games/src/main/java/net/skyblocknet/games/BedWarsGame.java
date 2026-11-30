package net.skyblocknet.games;
import java.util.*;
/** One BedWars match: teams, beds, respawn rules, elimination, win detection, generators, shop and team upgrades. Pure logic. */
public final class BedWarsGame {
    public enum State { RUNNING, ENDED } public enum Res { IRON, GOLD, DIAMOND, EMERALD } public enum Buy { OK, INSUFFICIENT, UNKNOWN, ELIMINATED, MAXED }
    public static final class Team { public final String name; public final List<UUID> members = new ArrayList<>(); public boolean bed = true; public int forge, sharp, prot; Team(String n) { name = n; } }
    public record ShopItem(String id, Res res, int price, int qty) {}
    public static final List<ShopItem> SHOP = List.of(new ShopItem("wool", Res.IRON, 4, 16), new ShopItem("wood_planks", Res.GOLD, 4, 16), new ShopItem("stone_sword", Res.IRON, 10, 1), new ShopItem("iron_sword", Res.GOLD, 7, 1),
        new ShopItem("diamond_sword", Res.EMERALD, 4, 1), new ShopItem("chain_armor", Res.IRON, 40, 1), new ShopItem("iron_armor", Res.GOLD, 12, 1), new ShopItem("diamond_armor", Res.EMERALD, 6, 1),
        new ShopItem("fireball", Res.IRON, 40, 1), new ShopItem("tnt", Res.GOLD, 4, 1), new ShopItem("golden_apple", Res.GOLD, 3, 1), new ShopItem("ender_pearl", Res.EMERALD, 4, 1));
    static final String[] COLORS = {"RED", "BLUE", "GREEN", "YELLOW", "AQUA", "WHITE", "PINK", "GRAY"}; public static final int RESPAWN_TICKS = 100;
    public final List<Team> teams = new ArrayList<>(); private final Map<UUID, Team> teamOf = new HashMap<>(); private final Set<UUID> eliminated = new HashSet<>(); private final Map<UUID, Integer> respawnAt = new HashMap<>();
    private final Map<UUID, EnumMap<Res, Integer>> inv = new HashMap<>(); private final Map<UUID, List<String>> bought = new HashMap<>(); private int tick, diamondPool, emeraldPool; private State state = State.RUNNING; private Team winner;
    public BedWarsGame(List<UUID> players, int teamSize) {
        if (players.size() < 1 || teamSize < 1) throw new IllegalArgumentException(); int n = (players.size() + teamSize - 1) / teamSize; if (n > COLORS.length) throw new IllegalArgumentException("too many teams");
        for (int i = 0; i < n; i++) teams.add(new Team(COLORS[i])); for (int i = 0; i < players.size(); i++) { Team t = teams.get(i % n); t.members.add(players.get(i)); teamOf.put(players.get(i), t); inv.put(players.get(i), new EnumMap<>(Res.class)); } checkWin(); }
    public synchronized State state() { return state; } public synchronized Optional<Team> winner() { return Optional.ofNullable(winner); } public Team teamOf(UUID p) { return teamOf.get(p); }
    public synchronized boolean isSpectator(UUID p) { return eliminated.contains(p); }
    public synchronized boolean breakBed(UUID breaker, Team target) { if (state != State.RUNNING || eliminated.contains(breaker) || teamOf.get(breaker) == null || teamOf.get(breaker) == target || !target.bed) return false; target.bed = false; return true; }
    public synchronized String playerDied(UUID u) { Team t = teamOf.get(u); if (t == null || state != State.RUNNING || eliminated.contains(u) || respawnAt.containsKey(u)) return "IGNORED";
        if (t.bed) { respawnAt.put(u, tick + RESPAWN_TICKS); return "RESPAWN"; } eliminated.add(u); checkWin(); return "ELIMINATED"; }
    public synchronized boolean respawn(UUID u) { Integer at = respawnAt.get(u); if (at == null || tick < at || eliminated.contains(u) || state != State.RUNNING) return false; respawnAt.remove(u); return true; }
    private void checkWin() { List<Team> alive = new ArrayList<>(); for (Team t : teams) if (t.bed || t.members.stream().anyMatch(m -> !eliminated.contains(m))) alive.add(t);
        if (alive.size() <= 1) { state = State.ENDED; winner = alive.size() == 1 ? alive.get(0) : null; } }
    public synchronized void tick(int n) { for (int i = 0; i < n && state == State.RUNNING; i++) { tick++;
        for (Team t : teams) { int iv = (int) (40 / (1 + 0.5 * t.forge)); if (tick % Math.max(1, iv) == 0) give(t, Res.IRON); if (tick % Math.max(1, iv * 4) == 0) give(t, Res.GOLD); }
        if (tick % 600 == 0) diamondPool++; if (tick % 1200 == 0) emeraldPool++; } }
    private void give(Team t, Res r) { for (UUID u : t.members) if (!eliminated.contains(u)) inv.get(u).merge(r, 1, Integer::sum); }
    public synchronized boolean claimGlobal(UUID p, Res r) { if (eliminated.contains(p) || !inv.containsKey(p)) return false; if (r == Res.DIAMOND && diamondPool > 0) { diamondPool--; } else if (r == Res.EMERALD && emeraldPool > 0) { emeraldPool--; } else return false; inv.get(p).merge(r, 1, Integer::sum); return true; }
    public synchronized int resources(UUID p, Res r) { return inv.getOrDefault(p, new EnumMap<>(Res.class)).getOrDefault(r, 0); }
    public synchronized void addResources(UUID p, Res r, int n) { if (inv.containsKey(p) && n > 0) inv.get(p).merge(r, n, Integer::sum); }
    public synchronized Buy buy(UUID p, String id) { if (eliminated.contains(p) || !inv.containsKey(p)) return Buy.ELIMINATED; ShopItem it = SHOP.stream().filter(s -> s.id().equals(id)).findFirst().orElse(null); if (it == null) return Buy.UNKNOWN;
        if (resources(p, it.res()) < it.price()) return Buy.INSUFFICIENT; inv.get(p).merge(it.res(), -it.price(), Integer::sum); bought.computeIfAbsent(p, k -> new ArrayList<>()).add(id + "x" + it.qty()); return Buy.OK; }
    public synchronized List<String> purchases(UUID p) { return new ArrayList<>(bought.getOrDefault(p, List.of())); }
    private static final int[] PROT = {5, 10, 20, 30}, FORGE = {2, 4, 6, 8};
    public synchronized Buy upgrade(UUID p, String type) { Team t = teamOf.get(p); if (t == null || eliminated.contains(p)) return Buy.ELIMINATED; int cost, lvl;
        switch (type) { case "sharpness" -> { if (t.sharp >= 1) return Buy.MAXED; cost = 4; lvl = 0; } case "protection" -> { if (t.prot >= 4) return Buy.MAXED; cost = PROT[t.prot]; lvl = 0; } case "forge" -> { if (t.forge >= 4) return Buy.MAXED; cost = FORGE[t.forge]; lvl = 0; } default -> { return Buy.UNKNOWN; } }
        if (resources(p, Res.DIAMOND) < cost) return Buy.INSUFFICIENT; inv.get(p).merge(Res.DIAMOND, -cost, Integer::sum);
        switch (type) { case "sharpness" -> t.sharp++; case "protection" -> t.prot++; default -> t.forge++; } return Buy.OK; }
}
