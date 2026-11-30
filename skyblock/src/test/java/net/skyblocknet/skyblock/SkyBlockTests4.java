package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import net.skyblocknet.common.world.BlockPlan; import java.nio.file.*; import java.util.*;
public class SkyBlockTests4 {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static int slotNamed(TestFake fk, UUID u, String name) { for (var e : fk.perPlayer.get(u).slots().entrySet()) if (e.getValue().name().equals(name)) return e.getKey(); return -1; }
    public static void main(String[] a) throws Exception {
        ProfileManager pm = new ProfileManager(new FileProfileRepository(Files.createTempDirectory("sb4"))); EconomyService eco = new EconomyService(pm); SkillService sk = new SkillService(eco); QuestService qs = new QuestService(eco, sk);
        TestFake fk = new TestFake(); Bazaar bz = new Bazaar(eco, new Claims()); Menus main = new Menus(pm, eco, bz, fk); SmithMenus sm = new SmithMenus(pm, eco, fk, main::main);
        PlayerProfile P = pm.load(UUID.randomUUID(), "P"); eco.grant(P, 1_000_000, "t"); NpcActions na = new NpcActions(pm, main, fk).withSmith(sm);
        // shops
        na.interact(P.uuid, NpcRegistry.Type.WEAPONSMITH); check("weaponsmith NPC opens shop", fk.perPlayer.get(P.uuid).title().equals("§8Weaponsmith"));
        long swords = fk.perPlayer.get(P.uuid).slots().values().stream().filter(x -> x.icon().equals("iron_sword")).count(); check("shop page shows 28 swords + pagination", swords == 28 && fk.perPlayer.get(P.uuid).slots().containsKey(53));
        long w0 = P.wallet(); fk.click(P.uuid, 10); check("buy sword charges + stores gear", GearBag.indices(P).size() == 1 && P.wallet() == w0 - 100 && GearBag.get(P, 0).get().def.id().equals("sword_000"));
        PlayerProfile poor = pm.load(UUID.randomUUID(), "poor"); eco.grant(poor, 50, "t"); fk.openMenu(poor.uuid, sm.shop(poor, "sword", 0)); fk.click(poor.uuid, 10); check("can't buy without coins", GearBag.indices(poor).isEmpty() && poor.wallet() == 50);
        na.interact(P.uuid, NpcRegistry.Type.ARMORSMITH); fk.click(P.uuid, 10); check("armor shop works", GearBag.indices(P).size() == 2 && GearBag.get(P, 1).get().def.type().equals("armor"));
        // reforge
        na.interact(P.uuid, NpcRegistry.Type.BLACKSMITH); check("blacksmith lists owned gear", fk.perPlayer.get(P.uuid).title().equals("§8Blacksmith") && fk.perPlayer.get(P.uuid).slots().size() >= 4);
        fk.click(P.uuid, 10); check("gear -> reforge menu", fk.perPlayer.get(P.uuid).title().equals("§8Reforge")); int sp = slotNamed(fk, P.uuid, "§aSpicy"); check("sword menu has weapon reforges only", sp > 0 && slotNamed(fk, P.uuid, "§aStrong") == -1);
        long w1 = P.wallet(); fk.click(P.uuid, sp); check("reforge applies, charges, persists", GearBag.get(P, 0).get().reforge == Reforge.SPICY && P.wallet() == w1 - 1000);
        // enchant
        na.interact(P.uuid, NpcRegistry.Type.ENCHANTER); fk.click(P.uuid, 11); check("armor enchant menu: protection yes, sharpness no", fk.perPlayer.get(P.uuid).title().equals("§8Enchanting") && slotNamed(fk, P.uuid, "§9Protection") > 0 && slotNamed(fk, P.uuid, "§9Sharpness") == -1);
        int pr = slotNamed(fk, P.uuid, "§9Protection"); long w2 = P.wallet(); fk.click(P.uuid, pr); fk.click(P.uuid, pr); check("enchant levels up twice, charges 500+1000", GearBag.get(P, 1).get().enchants.get(Enchant.PROTECTION) == 2 && P.wallet() == w2 - 1500);
        PlayerProfile re = PlayerProfile.deserialize(P.serialize()); check("gear survives save/load", GearBag.get(re, 0).get().reforge == Reforge.SPICY && GearBag.get(re, 1).get().enchants.get(Enchant.PROTECTION) == 2);
        // ore + mining
        OreWorld ow = OreWorld.build(); check("ore world populated", ow.size() > 300); var coal = MapPlan.area("coal_mine").get(); int ox = 0, oz = 0; for (var e : MapPlan.build(coal).entries()) if (e.getValue().equals("coal_ore") && e.getKey().y() == 70) { ox = e.getKey().x(); oz = e.getKey().z(); break; }
        MiningService ms = new MiningService(sk, qs); Random r = new Random(1); PlayerProfile M = pm.load(UUID.randomUUID(), "M"); check("floor/air is not ore", !ow.isOre(coal.x(), 69, coal.z()) && ms.mine(M, ow, coal.x(), 70, coal.z(), 0, 0, r).isEmpty());
        var got = ms.mine(M, ow, ox, 70, oz, 0, 1000, r); check("mine coal: item, xp, collection", got.isPresent() && M.get("item.coal") == 1 && M.get("skill.MINING") == 5 && M.get("coll.coal") == 1);
        check("can't mine twice (no dupes)", ms.mine(M, ow, ox, 70, oz, 0, 1500, r).isEmpty() && M.get("item.coal") == 1 && !ow.isMineable(ox, 70, oz));
        check("not due before 30s", ow.due(20_000).isEmpty()); var due = ow.due(31_001); check("respawns after 30s", due.size() == 1 && due.get(0).block().equals("coal_ore") && ow.isMineable(ox, 70, oz) && ow.due(99_999).isEmpty());
        PlayerProfile F = pm.load(UUID.randomUUID(), "F"); int lx = 0, lz = 0; for (var e : MapPlan.build(MapPlan.area("lapis_quarry").get()).entries()) if (e.getValue().equals("lapis_ore") && e.getKey().y() == 70) { lx = e.getKey().x(); lz = e.getKey().z(); break; }
        ms.mine(F, ow, lx, 70, lz, 200, 0, r); check("fortune multiplies drops (lapis 4 x3)", F.get("item.lapis") == 12);
        check("mining quest progress", QuestService.progress(M, QuestService.ALL.get(3)) == 1);
        // dungeon layout
        boolean conn = true, counts = true, bossFar = true, secrets = true, sym = true;
        for (int f = 1; f <= 7; f++) for (long seed = 1; seed <= 20; seed++) { DungeonLayout L = DungeonLayout.generate(f, seed); counts &= L.rooms.size() == 6 + f * 3 && L.rooms.stream().filter(x -> x.type() == DungeonLayout.Type.START).count() == 1 && L.rooms.stream().filter(x -> x.type() == DungeonLayout.Type.BOSS).count() == 1;
            secrets &= L.totalSecrets() == 3 + f; Map<String, Integer> dist = new HashMap<>(); Deque<DungeonLayout.Room> q = new ArrayDeque<>(List.of(L.start())); dist.put(L.start().gx() + "," + L.start().gz(), 0);
            while (!q.isEmpty()) { var c = q.poll(); for (var n : L.rooms) { String k = n.gx() + "," + n.gz(); if (!dist.containsKey(k) && Math.abs(n.gx() - c.gx()) + Math.abs(n.gz() - c.gz()) == 1 && L.door(c, n)) { dist.put(k, dist.get(c.gx() + "," + c.gz()) + 1); q.add(n); } } }
            conn &= dist.size() == L.rooms.size(); int bd = dist.get(L.boss().gx() + "," + L.boss().gz()); bossFar &= dist.values().stream().allMatch(d -> d <= bd);
            for (var x : L.rooms) for (var y : L.rooms) sym &= L.door(x, y) == L.door(y, x); }
        check("every layout connected (7 floors x 20 seeds)", conn); check("room/start/boss counts match DungeonRun rules", counts); check("boss is farthest room", bossFar); check("secrets total = 3+floor", secrets); check("doors symmetric", sym);
        check("deterministic by seed, varies across seeds", DungeonLayout.generate(4, 9).rooms.equals(DungeonLayout.generate(4, 9).rooms) && !DungeonLayout.generate(4, 9).rooms.equals(DungeonLayout.generate(4, 10).rooms));
        DungeonLayout L3 = DungeonLayout.generate(3, 5); BlockPlan dp = L3.plan(-8000, 100, 0); long chests = dp.countByBlock().getOrDefault("chest", 0); check("plan has one chest per secret", chests == L3.totalSecrets());
        var s0 = L3.start(); int rx = -8000 + s0.gx() * DungeonLayout.CELL + 2, rz = s0.gz() * DungeonLayout.CELL + 2; double[] spn = L3.spawn(-8000, 100, 0);
        check("start spawn on floor with headroom", dp.has((int) spn[0], 99, (int) spn[2]) && !dp.has((int) spn[0], 100, (int) spn[2]) && !dp.has((int) spn[0], 101, (int) spn[2]));
        boolean doorsOpen = true, wallsOk = false; for (var x : L3.rooms) for (var y : L3.rooms) if (Math.abs(x.gx() - y.gx()) + Math.abs(x.gz() - y.gz()) == 1 && L3.door(x, y) && (y.gx() > x.gx() || y.gz() > x.gz())) {
            int ax = -8000 + x.gx() * 24 + 2, az = x.gz() * 24 + 2; boolean east = y.gx() > x.gx(); for (int w = 9; w <= 11; w++) for (int h = 0; h < 4; h++) { int px = east ? ax + 19 : ax + w, pz = east ? az + w : az + 19; doorsOpen &= !dp.has(px, 100 + h, pz); }
            int cx = east ? ax + 20 : ax + 10, cz = east ? az + 10 : az + 20; doorsOpen &= dp.has(cx, 99, cz) && !dp.has(cx, 100, cz); wallsOk |= dp.has(east ? ax + 19 : ax + 8, 100, east ? az + 8 : az + 19); }
        check("door gaps open + corridor floor exists, walls elsewhere", doorsOpen && wallsOk);
        // dungeon manager + menus
        PartyService ps = new PartyService(); DungeonManager dm = new DungeonManager(ps, qs); DungeonMenus dmn = new DungeonMenus(pm, dm, ps, fk, main::main); PlayerProfile D = pm.load(UUID.randomUUID(), "D"), E = pm.load(UUID.randomUUID(), "E"); eco.grant(D, 1000, "t");
        NpcActions nd = new NpcActions(pm, main, fk).withDungeon(dmn); nd.interact(D.uuid, NpcRegistry.Type.DUNGEON); check("dungeon NPC opens menu", fk.perPlayer.get(D.uuid).title().equals("§8Dungeon"));
        fk.click(D.uuid, 11); check("floor 2 locked until floor 1 cleared", dm.runOf(D.uuid).isEmpty() && fk.msgs.get(fk.msgs.size() - 1).contains("LOCKED"));
        int placed0 = fk.placed, tps0 = fk.tps.size(); fk.click(D.uuid, 10); var run = dm.runOf(D.uuid); check("floor 1 starts: blocks placed once, teleported, quest done", run.isPresent() && fk.placed == placed0 + 1 && fk.tps.size() == tps0 + 1 && QuestService.done(D, QuestService.ALL.get(5)) && D.get("item.sword_000") == 1);
        fk.openMenu(D.uuid, dmn.floors(D)); fk.click(D.uuid, 10); check("can't start while in a run", fk.msgs.get(fk.msgs.size() - 1).contains("ALREADY_IN_RUN") && fk.placed == placed0 + 1);
        var st = run.get(); for (int i = 0; i < st.run().totalRooms; i++) st.run().clearRoom(); st.run().hitBoss(st.run().bossHp()); Map<UUID, PlayerProfile> on = Map.of(D.uuid, D); check("finish pays and unlocks floor 2", dm.finish(st, on, eco) && D.get("dungeon.cleared.1") == 1 && DungeonManager.unlocked(D, 2) && dm.runOf(D.uuid).isEmpty() && D.get("dungeon.xp") > 0);
        ps.create(D.uuid); ps.invite(D.uuid, E.uuid); fk.openMenu(E.uuid, dmn.floors(E)); fk.click(E.uuid, 29); fk.openMenu(D.uuid, dmn.floors(D)); int tp1 = fk.tps.size(); fk.click(D.uuid, 11);
        check("party of 2 starts floor 2 -> both teleported (E has not cleared floor 1 -> locked)", fk.msgs.get(fk.msgs.size() - 1).contains("LOCKED") && fk.tps.size() == tp1); E.add("dungeon.cleared.1", 1); fk.openMenu(D.uuid, dmn.floors(D)); fk.click(D.uuid, 11);
        check("once all unlocked, whole party teleports", fk.tps.size() == tp1 + 2 && dm.runOf(E.uuid).isPresent()); fk.openMenu(E.uuid, dmn.floors(E)); fk.click(E.uuid, 12); check("non-leader cannot start", fk.msgs.get(fk.msgs.size() - 1).contains("ALREADY_IN_RUN") || fk.msgs.get(fk.msgs.size() - 1).contains("NOT_LEADER"));
        System.out.println(fails == 0 ? "ALL SKYBLOCK4 TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
