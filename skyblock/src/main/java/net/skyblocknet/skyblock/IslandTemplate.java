package net.skyblocknet.skyblock;
import net.skyblocknet.common.world.BlockPlan;
/** The classic starter island: 7x7 grass/dirt with a tree, a chest and a bedrock core. */
public final class IslandTemplate {
    public static final int BASE_Y = 64, SPAWN_Y = 65;
    public static BlockPlan plan(int ox, int oz) { BlockPlan p = new BlockPlan();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { p.set(ox + dx, BASE_Y, oz + dz, "grass_block"); p.set(ox + dx, BASE_Y - 1, oz + dz, "dirt"); p.set(ox + dx, BASE_Y - 2, oz + dz, "dirt"); }
        p.set(ox, BASE_Y - 2, oz, "bedrock");
        for (int h = 1; h <= 4; h++) p.set(ox - 2, BASE_Y + h, oz - 2, "oak_log");
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int h = 4; h <= 6; h++) { if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue; if (dx == 0 && dz == 0 && h < 6) { } if (!p.has(ox - 2 + dx, BASE_Y + h, oz - 2 + dz)) p.set(ox - 2 + dx, BASE_Y + h, oz - 2 + dz, "oak_leaves"); }
        p.set(ox + 2, BASE_Y + 1, oz + 1, "chest"); return p; }
    public static double[] spawn(int ox, int oz) { return new double[]{ox + 0.5, SPAWN_Y, oz + 0.5}; }
}
