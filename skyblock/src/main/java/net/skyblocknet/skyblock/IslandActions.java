package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import java.util.*;
public final class IslandActions {
    private final IslandService islands; private final PlatformAdapter plat;
    public IslandActions(IslandService i, PlatformAdapter p) { islands = i; plat = p; }
    /** Teleport to your island, creating and building it first if you don't have one. */
    public void home(UUID p) { var existing = islands.of(p); boolean created = existing.isEmpty(); var i = created ? islands.create(p).orElseThrow() : existing.get();
        if (created) { plat.placeBlocks(IslandTemplate.plan(i.originX(), i.originZ())); plat.message(p, "§aYour island has been created!"); }
        double[] s = IslandTemplate.spawn(i.originX(), i.originZ()); plat.teleport(p, "world", s[0], s[1], s[2]); }
    public void hub(UUID p) { double[] s = MapPlan.spawn(MapPlan.area("hub").orElseThrow()); plat.teleport(p, "world", s[0], s[1], s[2]); }
}
