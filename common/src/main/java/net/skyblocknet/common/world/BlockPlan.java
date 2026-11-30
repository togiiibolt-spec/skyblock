package net.skyblocknet.common.world;
import java.util.*;
/** A set of blocks to place (position -> vanilla block id like "stone_bricks"). Platform-independent, so maps are testable without Minecraft. */
public final class BlockPlan {
    public record Pos(int x, int y, int z) {}
    private final Map<Pos, String> blocks = new LinkedHashMap<>();
    public BlockPlan set(int x, int y, int z, String id) { blocks.put(new Pos(x, y, z), id.intern()); return this; }
    public String get(int x, int y, int z) { return blocks.get(new Pos(x, y, z)); }
    public boolean has(int x, int y, int z) { return blocks.containsKey(new Pos(x, y, z)); }
    public int size() { return blocks.size(); }
    public Set<Map.Entry<Pos, String>> entries() { return java.util.Collections.unmodifiableMap(blocks).entrySet(); }
    public BlockPlan fillBox(int x1, int y1, int z1, int x2, int y2, int z2, String id) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, id); return this; }
    public BlockPlan disc(int cx, int y, int cz, int r, String id) { for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (dx * dx + dz * dz <= r * r) set(cx + dx, y, cz + dz, id); return this; }
    public Map<String, Integer> countByBlock() { Map<String, Integer> m = new TreeMap<>(); blocks.values().forEach(b -> m.merge(b, 1, Integer::sum)); return m; }
}
