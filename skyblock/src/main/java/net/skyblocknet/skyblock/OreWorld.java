package net.skyblocknet.skyblock;
import net.skyblocknet.common.world.BlockPlan; import java.util.*;
/** Every mineable ore block in the mining areas. Mining one replaces it with bedrock; it comes back after RESPAWN_MS. */
public final class OreWorld {
    public record Ore(int x, int y, int z, String block) {}
    public static final long RESPAWN_MS = 30_000; public static final String PLACEHOLDER = "bedrock";
    private final Map<BlockPlan.Pos, String> ores = new HashMap<>(); private final Map<BlockPlan.Pos, Long> mined = new HashMap<>();
    public static OreWorld build() { OreWorld w = new OreWorld();
        for (MapPlan.Area a : MapPlan.areas()) if (MapPlan.hasOre(a.id())) for (var e : MapPlan.build(a).entries()) if (e.getKey().y() == a.y() && MapPlan.isOreBlock(e.getValue())) w.ores.put(e.getKey(), e.getValue());
        return w; }
    public synchronized int size() { return ores.size(); }
    public synchronized boolean isMineable(int x, int y, int z) { var p = new BlockPlan.Pos(x, y, z); return ores.containsKey(p) && !mined.containsKey(p); }
    public synchronized boolean isOre(int x, int y, int z) { return ores.containsKey(new BlockPlan.Pos(x, y, z)); }
    /** Returns the ore block id if it was mineable now; otherwise empty (not an ore, or already mined). */
    public synchronized Optional<String> mine(int x, int y, int z, long now) { var p = new BlockPlan.Pos(x, y, z); if (!ores.containsKey(p) || mined.containsKey(p)) return Optional.empty(); mined.put(p, now + RESPAWN_MS); return Optional.of(ores.get(p)); }
    /** Ores whose respawn time has come (removed from the mined set; caller places the blocks back). */
    public synchronized List<Ore> due(long now) { List<Ore> out = new ArrayList<>(); var it = mined.entrySet().iterator();
        while (it.hasNext()) { var e = it.next(); if (e.getValue() <= now) { out.add(new Ore(e.getKey().x(), e.getKey().y(), e.getKey().z(), ores.get(e.getKey()))); it.remove(); } } return out; }
}
