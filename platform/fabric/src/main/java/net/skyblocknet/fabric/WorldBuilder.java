package net.skyblocknet.fabric;
import net.minecraft.core.BlockPos; import net.minecraft.core.registries.BuiltInRegistries; import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel; import net.minecraft.world.level.block.*; import net.minecraft.world.level.block.state.BlockState;
import net.skyblocknet.common.world.BlockPlan; import java.util.*; import java.util.function.Supplier;
/**
 * Places BlockPlans into the overworld a few thousand blocks per tick (no big lag spike). Plans can be lazy so the 20-area map
 * is generated one area at a time. [VERIFY on 26.1] Identifier.withDefaultNamespace, registry getValue, ServerLevel.setBlock(pos,state,flags).
 */
final class WorldBuilder {
    private final ServerLevel level; private final Deque<Supplier<BlockPlan>> pending = new ArrayDeque<>(); private Iterator<Map.Entry<BlockPlan.Pos, String>> cur;
    private final Map<String, BlockState> cache = new HashMap<>(); private final List<Runnable> whenIdle = new ArrayList<>(); long placed;
    WorldBuilder(ServerLevel level) { this.level = level; }
    void addPlan(BlockPlan p) { pending.add(() -> p); }
    void addLazy(Supplier<BlockPlan> s) { pending.add(s); }
    void whenIdle(Runnable r) { whenIdle.add(r); }
    boolean busy() { return cur != null || !pending.isEmpty(); }
    private BlockState state(String id) { return cache.computeIfAbsent(id, k -> { Block b = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(k)); return b == Blocks.AIR && !k.equals("air") ? null : b.defaultBlockState(); }); }
    void step(int max) {
        int n = 0;
        while (n < max) {
            if (cur == null || !cur.hasNext()) {
                if (pending.isEmpty()) { cur = null; if (!whenIdle.isEmpty()) { List<Runnable> r = new ArrayList<>(whenIdle); whenIdle.clear(); r.forEach(Runnable::run); } return; }
                cur = pending.poll().get().entries().iterator(); continue; }
            var e = cur.next(); BlockState st = state(e.getValue()); if (st == null) continue;   // unknown block id: skip, never crash
            level.setBlock(new BlockPos(e.getKey().x(), e.getKey().y(), e.getKey().z()), st, 2); n++; placed++;
        }
    }
}
