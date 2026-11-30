package net.skyblocknet.skyblock;
import net.skyblocknet.common.world.BlockPlan; import java.util.*;
/** Seeded Catacombs layout on a grid: connected rooms, start + farthest boss room, secrets spread over non-start/boss rooms. */
public final class DungeonLayout {
    public enum Type { START, MOB, PUZZLE, TRAP, BOSS }
    public record Room(int gx, int gz, Type type, int secrets) {}
    public static final int CELL = 24, GRID = 7, ROOM = 20;
    public final int floor; public final List<Room> rooms; private final Set<String> doors;
    private DungeonLayout(int floor, List<Room> rooms, Set<String> doors) { this.floor = floor; this.rooms = rooms; this.doors = doors; }
    private static String key(int ax, int az, int bx, int bz) { return (ax < bx || (ax == bx && az < bz)) ? ax + "," + az + "-" + bx + "," + bz : bx + "," + bz + "-" + ax + "," + az; }
    public boolean door(Room a, Room b) { return doors.contains(key(a.gx(), a.gz(), b.gx(), b.gz())); }
    public Room start() { return rooms.stream().filter(r -> r.type() == Type.START).findFirst().orElseThrow(); } public Room boss() { return rooms.stream().filter(r -> r.type() == Type.BOSS).findFirst().orElseThrow(); }
    public int totalSecrets() { return rooms.stream().mapToInt(Room::secrets).sum(); }
    public static DungeonLayout generate(int floor, long seed) {
        if (floor < 1 || floor > 7) throw new IllegalArgumentException("floor 1-7"); Random rnd = new Random(seed * 31 + floor); int n = 6 + floor * 3; List<int[]> cells = new ArrayList<>(); Set<String> taken = new HashSet<>(); Set<String> doors = new HashSet<>();
        int[] start = {GRID / 2, GRID / 2}; cells.add(start); taken.add(start[0] + "," + start[1]); int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (cells.size() < n) { int[] from = cells.get(rnd.nextInt(cells.size())); int[] d = dirs[rnd.nextInt(4)]; int nx = from[0] + d[0], nz = from[1] + d[1]; if (nx < 0 || nz < 0 || nx >= GRID || nz >= GRID || taken.contains(nx + "," + nz)) continue;
            cells.add(new int[]{nx, nz}); taken.add(nx + "," + nz); doors.add(key(from[0], from[1], nx, nz)); }
        for (int[] c : cells) for (int[] d : new int[][]{{1, 0}, {0, 1}}) { int nx = c[0] + d[0], nz = c[1] + d[1]; if (taken.contains(nx + "," + nz) && !doors.contains(key(c[0], c[1], nx, nz)) && rnd.nextDouble() < 0.2) doors.add(key(c[0], c[1], nx, nz)); }
        // BFS distance from start -> boss is farthest
        Map<String, Integer> dist = new HashMap<>(); Deque<int[]> q = new ArrayDeque<>(); q.add(start); dist.put(start[0] + "," + start[1], 0);
        while (!q.isEmpty()) { int[] c = q.poll(); for (int[] d : dirs) { int nx = c[0] + d[0], nz = c[1] + d[1]; String k = nx + "," + nz; if (taken.contains(k) && !dist.containsKey(k) && doors.contains(key(c[0], c[1], nx, nz))) { dist.put(k, dist.get(c[0] + "," + c[1]) + 1); q.add(new int[]{nx, nz}); } } }
        int[] boss = null; int best = -1; for (int[] c : cells) { int dd = dist.getOrDefault(c[0] + "," + c[1], -1); if (dd > best) { best = dd; boss = c; } }
        List<int[]> cand = new ArrayList<>(); for (int[] c : cells) if (c != start && c != boss) cand.add(c); java.util.Collections.shuffle(cand, rnd); int[] sec = new int[cand.size()]; int total = 3 + floor; for (int s = 0; s < total; s++) sec[s % cand.size()]++;
        Map<String, Integer> secBy = new HashMap<>(); for (int i = 0; i < cand.size(); i++) secBy.put(cand.get(i)[0] + "," + cand.get(i)[1], sec[i]);
        Type[] mid = {Type.MOB, Type.MOB, Type.PUZZLE, Type.TRAP}; List<Room> rooms = new ArrayList<>();
        for (int[] c : cells) { String k = c[0] + "," + c[1]; Type t = c == start ? Type.START : c == boss ? Type.BOSS : mid[rnd.nextInt(mid.length)]; rooms.add(new Room(c[0], c[1], t, secBy.getOrDefault(k, 0))); }
        return new DungeonLayout(floor, List.copyOf(rooms), doors); }
    public double[] spawn(int ox, int oy, int oz) { Room s = start(); return new double[]{ox + s.gx() * CELL + 2 + ROOM / 2.0, oy, oz + s.gz() * CELL + 2 + ROOM / 2.0}; }
    private static final Map<Type, String> FLOOR = Map.of(Type.START, "polished_deepslate", Type.MOB, "deepslate_tiles", Type.PUZZLE, "cut_sandstone", Type.TRAP, "mossy_stone_bricks", Type.BOSS, "obsidian");
    /** Build the dungeon. Room interior is 18x18 inside 1-thick walls (local 0..19), height 6, doors 3 wide in the middle of a side, joined by 4-block corridors. */
    public BlockPlan plan(int ox, int oy, int oz) { BlockPlan p = new BlockPlan(); Map<String, Room> at = new HashMap<>(); for (Room r : rooms) at.put(r.gx() + "," + r.gz(), r);
        for (Room r : rooms) { int rx = ox + r.gx() * CELL + 2, rz = oz + r.gz() * CELL + 2;
            for (int lx = 0; lx < ROOM; lx++) for (int lz = 0; lz < ROOM; lz++) { p.set(rx + lx, oy - 1, rz + lz, FLOOR.get(r.type())); p.set(rx + lx, oy + 6, rz + lz, "deepslate_bricks"); boolean wall = lx == 0 || lz == 0 || lx == ROOM - 1 || lz == ROOM - 1; if (wall) for (int h = 0; h < 6; h++) p.set(rx + lx, oy + h, rz + lz, "stone_bricks"); }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) { Room nb = at.get((r.gx() + d[0]) + "," + (r.gz() + d[1])); if (nb == null || !door(r, nb)) continue;
                for (int w = 9; w <= 11; w++) { int wx = d[0] != 0 ? (d[0] > 0 ? rx + ROOM - 1 : rx) : rx + w, wz = d[0] != 0 ? rz + w : (d[1] > 0 ? rz + ROOM - 1 : rz); for (int h = 0; h < 4; h++) p.fillBox(wx, oy + h, wz, wx, oy + h, wz, "air_gap"); }
                if (d[0] > 0 || d[1] > 0) for (int c = 0; c < 4; c++) for (int w = 8; w <= 12; w++) { int cx = d[0] != 0 ? rx + ROOM + c : rx + w, cz = d[0] != 0 ? rz + w : rz + ROOM + c; boolean side = w == 8 || w == 12;
                    p.set(cx, oy - 1, cz, "deepslate_tiles"); p.set(cx, oy + 4, cz, "deepslate_bricks"); if (side) for (int h = 0; h < 4; h++) p.set(cx, oy + h, cz, "stone_bricks"); } }
            for (int s = 0; s < r.secrets(); s++) p.set(rx + 2 + s * 2, oy, rz + 2, "chest"); }
        // carve doorways: remove the wall blocks marked as gaps (air_gap markers are not real blocks)
        BlockPlan clean = new BlockPlan(); Set<BlockPlan.Pos> gaps = new HashSet<>(); for (var e : p.entries()) if (e.getValue().equals("air_gap")) gaps.add(e.getKey());
        for (var e : p.entries()) if (!e.getValue().equals("air_gap") && !gaps.contains(e.getKey())) clean.set(e.getKey().x(), e.getKey().y(), e.getKey().z(), e.getValue()); return clean; }
}
