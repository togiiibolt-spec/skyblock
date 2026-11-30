package net.skyblocknet.games;
import net.skyblocknet.common.world.BlockPlan; import java.util.*;
/** Generated PvP arenas and the BedWars map. Positions are in the shared overworld; per-match copies come from ServerInstance routing later. */
public final class ArenaMaps {
    public record PvpArena(PvpService.Arena type, int cx, int y, int cz, double[] spawnA, double[] spawnB, int half, boolean walled, int voidY) {}
    public static final Map<PvpService.Arena, List<String>> KITS = Map.of(PvpService.Arena.CLASSIC, List.of("diamond_sword", "bow", "arrow", "golden_apple", "iron_chestplate"),
        PvpService.Arena.NODEBUFF, List.of("diamond_sword", "ender_pearl", "splash_potion_healing", "diamond_chestplate"), PvpService.Arena.BOXING, List.of(), PvpService.Arena.SUMO, List.of(),
        PvpService.Arena.BUILD, List.of("iron_sword", "oak_planks", "shears", "golden_apple"), PvpService.Arena.FFA, List.of("iron_sword", "bow", "arrow", "golden_apple", "iron_chestplate"), PvpService.Arena.DUELS, List.of("iron_sword", "bow", "arrow", "golden_apple"));
    private static final int[] HALF = {15, 15, 8, 8, 20, 30, 15};
    public static List<PvpArena> pvp() { List<PvpArena> l = new ArrayList<>(); PvpService.Arena[] t = PvpService.Arena.values();
        for (int i = 0; i < t.length; i++) { int cx = -3000 + i * 200, h = HALF[i]; boolean sumo = t[i] == PvpService.Arena.SUMO, ffa = t[i] == PvpService.Arena.FFA; int off = sumo ? 5 : Math.max(3, h - 4);
            l.add(new PvpArena(t[i], cx, 70, 0, new double[]{cx - off + 0.5, 70, 0.5}, new double[]{cx + off + 0.5, 70, 0.5}, h, !sumo && !ffa, sumo ? 65 : 50)); } return l; }
    public static BlockPlan plan(PvpArena a) { BlockPlan p = new BlockPlan(); int y = a.y(), h = a.half(); boolean round = a.type() == PvpService.Arena.SUMO || a.type() == PvpService.Arena.FFA;
        String floor = switch (a.type()) { case SUMO -> "smooth_quartz"; case BOXING -> "white_concrete"; case FFA -> "grass_block"; case BUILD -> "sandstone"; default -> "stone"; };
        if (round) p.disc(a.cx(), y - 1, a.cz(), a.type() == PvpService.Arena.SUMO ? 8 : h, floor); else p.fillBox(a.cx() - h, y - 1, a.cz() - h, a.cx() + h, y - 1, a.cz() + h, floor);
        if (a.walled()) for (int i = -h; i <= h; i++) for (int k = 0; k < 4; k++) { p.set(a.cx() + i, y + k, a.cz() - h, "stone_bricks"); p.set(a.cx() + i, y + k, a.cz() + h, "stone_bricks"); p.set(a.cx() - h, y + k, a.cz() + i, "stone_bricks"); p.set(a.cx() + h, y + k, a.cz() + i, "stone_bricks"); }
        if (a.type() == PvpService.Arena.FFA) for (int[] c : new int[][]{{-12, -12}, {12, 12}, {-12, 12}, {12, -12}}) p.fillBox(a.cx() + c[0], y, a.cz() + c[1], a.cx() + c[0], y + 3, a.cz() + c[1], "cobblestone");
        return p; }
    public static boolean fellOff(PvpArena a, double yNow) { return yNow < a.voidY(); }

    // ---- BedWars ----
    public record Island(String team, int cx, int cz, double[] spawn, int[] bedFoot, int[] bedHead, int[] gen) {}
    public static final int BW_X = -5000, BW_Y = 70, BW_Z = 0, RING = 60, ISLAND_R = 5, MID_R = 12;
    private static final Map<String, String> WOOL = Map.of("RED", "red", "BLUE", "blue", "GREEN", "green", "YELLOW", "yellow", "AQUA", "cyan", "WHITE", "white", "PINK", "pink", "GRAY", "gray");
    public static List<Island> bedwarsIslands() { List<Island> l = new ArrayList<>();
        for (int i = 0; i < BedWarsGame.COLORS.length; i++) { double ang = 2 * Math.PI * i / BedWarsGame.COLORS.length, c = Math.cos(ang), s = Math.sin(ang); int cx = BW_X + (int) Math.round(RING * c), cz = BW_Z + (int) Math.round(RING * s);
            int bx = cx - (int) Math.round(3 * c), bz = cz - (int) Math.round(3 * s); boolean alongX = Math.abs(c) < Math.abs(s);   // bed head sits one block sideways so the two halves are adjacent
            l.add(new Island(BedWarsGame.COLORS[i], cx, cz, new double[]{cx + 0.5, BW_Y, cz + 0.5}, new int[]{bx, BW_Y, bz}, new int[]{alongX ? bx + 1 : bx, BW_Y, alongX ? bz : bz + 1}, new int[]{cx + (int) Math.round(3 * c), BW_Y - 1, cz + (int) Math.round(3 * s)})); } return l; }
    public static int[][] diamondGens() { return new int[][]{{BW_X + 8, BW_Z}, {BW_X - 8, BW_Z}, {BW_X, BW_Z + 8}, {BW_X, BW_Z - 8}}; }
    public static BlockPlan bedwarsPlan() { BlockPlan p = new BlockPlan(); p.disc(BW_X, BW_Y - 1, BW_Z, MID_R, "end_stone"); p.disc(BW_X, BW_Y - 2, BW_Z, MID_R, "end_stone_bricks");
        for (int[] d : diamondGens()) p.set(d[0], BW_Y - 1, d[1], "diamond_block"); p.set(BW_X, BW_Y - 1, BW_Z, "emerald_block");
        for (Island is : bedwarsIslands()) { String w = WOOL.get(is.team()); p.disc(is.cx(), BW_Y - 1, is.cz(), ISLAND_R, w + "_wool"); p.disc(is.cx(), BW_Y - 2, is.cz(), ISLAND_R - 1, "end_stone"); p.set(is.gen()[0], is.gen()[1], is.gen()[2], "iron_block");
            p.set(is.bedFoot()[0], is.bedFoot()[1], is.bedFoot()[2], w + "_bed"); p.set(is.bedHead()[0], is.bedHead()[1], is.bedHead()[2], w + "_bed"); }
        return p; }
    /** Even spread: 2 teams -> opposite islands, 4 teams -> every second island, 8 teams -> all. */
    public static int islandIndex(int teamIndex, int teamCount) { return teamIndex * BedWarsGame.COLORS.length / teamCount; }
    public static Map<UUID, double[]> spawns(BedWarsGame g) { Map<UUID, double[]> m = new LinkedHashMap<>(); List<Island> isl = bedwarsIslands();
        for (int t = 0; t < g.teams.size(); t++) for (UUID u : g.teams.get(t).members) m.put(u, isl.get(islandIndex(t, g.teams.size())).spawn()); return m; }
    /** Queue match -> running game + where each player appears. */
    public static BedWarsGame startMatch(QueueService.Match m, QueueService.Mode mode) { return new BedWarsGame(m.players(), mode.teamSize()); }
}
