package net.skyblocknet.skyblock;
import net.skyblocknet.common.world.BlockPlan; import java.util.*;
public class MapTests {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) {
        List<MapPlan.Area> areas = MapPlan.areas(); check("lobby + 20 areas", areas.size() == 21);
        boolean spawnOk = true, gatesFree = true, framesOk = true, labelOk = true, inFloor = true; int total = 0;
        for (MapPlan.Area ar : areas) { BlockPlan p = MapPlan.build(ar); total += p.size(); double[] s = MapPlan.spawn(ar); int sx = (int) Math.floor(s[0]), sz = (int) Math.floor(s[2]);
            spawnOk &= p.has(sx, ar.y() - 1, sz) && !p.has(sx, ar.y(), sz) && !p.has(sx, ar.y() + 1, sz);
            for (MapPlan.Gate g : MapPlan.gates(ar)) { for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int h = 0; h <= 3; h++) gatesFree &= !p.has(g.cx() + dx, g.y() + h, g.cz() + dz);
                int ex = g.alongZ() ? 0 : 2, ez = g.alongZ() ? 2 : 0; framesOk &= p.has(g.cx() + ex, g.y(), g.cz() + ez) && p.has(g.cx() - ex, g.y(), g.cz() - ez) && p.has(g.cx(), g.y() + 4, g.cz()) && p.has(g.cx(), g.y() - 1, g.cz());
                inFloor &= Math.hypot(g.cx() - ar.x(), g.cz() - ar.z()) + 3 < MapPlan.RADIUS; }
            labelOk &= MapPlan.holograms(ar).size() == MapPlan.gates(ar).size() + 1; }
        check("every spawn stands on solid floor with headroom", spawnOk); check("gate interiors are walkable (no blocks)", gatesFree); check("gate frames + floor under gates exist", framesOk); check("gates sit inside the platform", inFloor); check("hologram per gate + area title", labelOk);
        check("plan size sane (<1M blocks)", total > 100_000 && total < 1_000_000);
        // gates don't overlap each other
        boolean spaced = true; for (MapPlan.Area ar : areas) { var g = MapPlan.gates(ar); for (int i = 0; i < g.size(); i++) for (int j = i + 1; j < g.size(); j++) spaced &= Math.hypot(g.get(i).cx() - g.get(j).cx(), g.get(i).cz() - g.get(j).cz()) >= 8; } check("gates in an area are spaced >= 8 blocks", spaced);
        // areas don't overlap
        boolean apart = true; for (int i = 0; i < areas.size(); i++) for (int j = i + 1; j < areas.size(); j++) apart &= Math.hypot(areas.get(i).x() - areas.get(j).x(), areas.get(i).z() - areas.get(j).z()) > 2 * MapPlan.RADIUS + 10; check("areas do not overlap", apart);
        // ores only in mining areas and not in gates (covered above)
        check("coal mine has coal ore", MapPlan.build(MapPlan.area("coal_mine").get()).countByBlock().getOrDefault("coal_ore", 0) > 20); check("hub has no ore", MapPlan.build(MapPlan.area("hub").get()).countByBlock().getOrDefault("coal_ore", 0) == 0);
        check("themed floors", MapPlan.build(MapPlan.area("the_end").get()).get(MapPlan.area("the_end").get().x() + 10, 69, MapPlan.area("the_end").get().z()).equals("end_stone"));
        // portal service
        PortalService ps = new PortalService(); UUID u = UUID.randomUUID(); var hubGate = ps.gates().stream().filter(g -> g.from().equals("hub") && g.to().equals("coal_mine")).findFirst().get();
        check("outside gate: nothing", ps.check(u, 0.5, 70, 0.5, 0).isEmpty()); var d = ps.check(u, hubGate.cx() + 0.5, 70, hubGate.cz() + 0.5, 1000);
        var coal = MapPlan.area("coal_mine").get(); check("walk into gate -> destination spawn", d.isPresent() && d.get().areaId().equals("coal_mine") && d.get().x() == coal.x() + 0.5 && d.get().y() == 70);
        check("cooldown blocks ping-pong", ps.check(u, hubGate.cx() + 0.5, 70, hubGate.cz() + 0.5, 2000).isEmpty() && ps.check(u, hubGate.cx() + 0.5, 70, hubGate.cz() + 0.5, 4001).isPresent());
        check("jumping through (y+3) still triggers, above frame doesn't", ps.check(UUID.randomUUID(), hubGate.cx() + 0.5, 73.5, hubGate.cz() + 0.5, 0).isPresent() && ps.check(UUID.randomUUID(), hubGate.cx() + 0.5, 76, hubGate.cz() + 0.5, 0).isEmpty());
        var islandGate = ps.gates().stream().filter(g -> g.to().equals("island")).findFirst().get(); check("island gate is virtual", ps.check(UUID.randomUUID(), islandGate.cx() + 0.5, 70, islandGate.cz() + 0.5, 0).get().areaId().equals("island"));
        // spec's progression is walkable, from the lobby, both ways
        Set<String> fromLobby = ps.reachable("lobby"); check("everything reachable from lobby", fromLobby.containsAll(areas.stream().map(MapPlan.Area::id).toList()) && fromLobby.contains("island"));
        boolean back = true; for (MapPlan.Area ar : areas) back &= ps.reachable(ar.id()).contains("hub") && ps.reachable(ar.id()).contains("lobby"); check("can walk back to hub and lobby from every area", back);
        check("spec chain: coal -> gold -> deep -> diamond -> obsidian", ps.gates().stream().anyMatch(g -> g.from().equals("coal_mine") && g.to().equals("gold_mine")) && ps.gates().stream().anyMatch(g -> g.from().equals("gold_mine") && g.to().equals("deep_caverns"))
            && ps.gates().stream().anyMatch(g -> g.from().equals("deep_caverns") && g.to().equals("diamond_reserve")) && ps.gates().stream().anyMatch(g -> g.from().equals("diamond_reserve") && g.to().equals("obsidian_sanctuary")));
        // islands
        BlockPlan isl = IslandTemplate.plan(5000, 10000); double[] sp = IslandTemplate.spawn(5000, 10000);
        check("island: bedrock, tree, chest", isl.has(5000, 62, 10000) && isl.get(5000, 62, 10000).equals("bedrock") && isl.has(4998, 66, 9998) && isl.get(5002, 65, 10001).equals("chest"));
        check("island spawn on grass with headroom", isl.get(5000, 64, 10000).equals("grass_block") && !isl.has(5000, 65, 10000) && !isl.has(5000, 66, 10000) && sp[1] == 65);
        check("island fits inside border radius 80", isl.entries().stream().allMatch(e -> Math.abs(e.getKey().x() - 5000) <= 6 && Math.abs(e.getKey().z() - 10000) <= 6));
        var is = new IslandService(); var i0 = is.create(UUID.randomUUID()).get(); check("islands never overlap hub areas", i0.originZ() >= 10_000 && areas.stream().allMatch(ar -> Math.abs(ar.z() - i0.originZ()) > 100));
        UUID ow = UUID.randomUUID(), mem = UUID.randomUUID(), vis = UUID.randomUUID(); var ii = is.create(ow).get(); is.addMember(ow, mem);
        check("island build rights: owner/member yes, visitor no, outside border no", is.canBuild(ow, ii.originX() + 10, ii.originZ() - 10) && is.canBuild(mem, ii.originX(), ii.originZ()) && !is.canBuild(vis, ii.originX(), ii.originZ()) && !is.canBuild(ow, ii.originX() + 500, ii.originZ()));
        // npc layout
        NpcRegistry nr = new NpcRegistry(); var errs = nr.load(MapPlan.defaultNpcConfig()); check("generated NPC config parses clean", errs.isEmpty() && nr.spawns().size() == MapPlan.npcSpawns().size());
        check("all 19 NPC types present", nr.spawns().stream().map(NpcRegistry.Spawn::type).distinct().count() == 19);
        boolean onPlatform = true; for (var s : nr.spawns()) { boolean ok = false; for (MapPlan.Area ar : areas) if (Math.hypot(s.x() - ar.x(), s.z() - ar.z()) < 12 && s.y() == ar.y()) ok = true; onPlatform &= ok; } check("every NPC stands on a platform", onPlatform);
        boolean notInGate = true; for (var s : nr.spawns()) for (var g : ps.gates()) notInGate &= !g.contains(s.x(), s.y(), s.z()); check("no NPC stands in a portal", notInGate);
        // actions
        TestFake fk = new TestFake(); IslandService is2 = new IslandService(); IslandActions ia = new IslandActions(is2, fk); UUID p = UUID.randomUUID(); ia.home(p);
        check("first home creates island + teleports", is2.of(p).isPresent() && fk.tps.size() == 1 && fk.placed == 1 && fk.msgs.get(0).contains("created")); ia.home(p); check("second home doesn't rebuild", fk.placed == 1 && fk.tps.size() == 2);
        System.out.println(fails == 0 ? "ALL MAP TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
