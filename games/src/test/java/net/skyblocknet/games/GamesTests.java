package net.skyblocknet.games;
import net.skyblocknet.common.profile.*; import java.nio.file.*; import java.util.*;
public class GamesTests {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static List<UUID> ids(int n) { List<UUID> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(UUID.randomUUID()); return l; }
    public static void main(String[] a) throws Exception {
        // queues
        QueueService q = new QueueService(QueueService.DEFAULT_MODES); List<UUID> p = ids(9);
        check("4 bedwars modes + duels", q.modes().size() == 8 && q.modes().stream().filter(m -> m.id().startsWith("bedwars")).count() == 4);
        boolean noEarly = true; for (int i = 0; i < 7; i++) noEarly &= q.join("bedwars_solo", p.get(i), 0).isEmpty(); check("no match until full", noEarly && q.waiting("bedwars_solo") == 7 && q.estimateSeconds("bedwars_solo") == 5);
        var m = q.join("bedwars_solo", p.get(7), 0); check("match at 8", m.isPresent() && m.get().players().size() == 8 && q.waiting("bedwars_solo") == 0);
        q.join("bedwars_doubles", p.get(0), 0); q.join("duels_sumo", p.get(0), 0); check("one queue per player", q.waiting("bedwars_doubles") == 0 && q.queueOf(p.get(0)).get().equals("duels_sumo"));
        check("leave queue", q.leave(p.get(0)) && !q.leave(p.get(0)) && q.waiting("duels_sumo") == 0); check("unknown mode", q.join("nope", p.get(0), 0).isEmpty());
        q.join("bedwars_4v4", p.get(0), 1000); q.join("bedwars_4v4", p.get(1), 1000); check("timed start with min players", q.tick(5000, 30_000, 2).isEmpty() && q.tick(31_001, 30_000, 2).size() == 1 && q.waiting("bedwars_4v4") == 0);
        // bedwars
        List<UUID> pl = ids(8); BedWarsGame g = new BedWarsGame(pl, 4); var red = g.teams.get(0); var blue = g.teams.get(1); UUID r0 = red.members.get(0), b0 = blue.members.get(0);
        check("2 teams of 4", g.teams.size() == 2 && red.members.size() == 4 && blue.members.size() == 4);
        check("can't break own bed", !g.breakBed(r0, red)); check("break enemy bed", g.breakBed(r0, blue) && !g.breakBed(r0, blue));
        check("bed alive -> respawn after delay", g.playerDied(r0).equals("RESPAWN") && !g.respawn(r0) && g.playerDied(r0).equals("IGNORED")); g.tick(BedWarsGame.RESPAWN_TICKS); check("respawn ok", g.respawn(r0));
        for (UUID u : blue.members) g.playerDied(u); check("no bed = final death", blue.members.stream().allMatch(g::isSpectator) && g.state() == BedWarsGame.State.ENDED && g.winner().get() == red);
        check("dead can't break beds / game over ignores deaths", !g.breakBed(b0, red) && g.playerDied(red.members.get(1)).equals("IGNORED"));
        BedWarsGame g2 = new BedWarsGame(ids(8), 1); check("solo: 8 teams", g2.teams.size() == 8 && g2.state() == BedWarsGame.State.RUNNING); try { new BedWarsGame(ids(9), 1); check("too many teams rejected", false); } catch (IllegalArgumentException e) { check("too many teams rejected", true); }
        // generators/shop/upgrades
        BedWarsGame g3 = new BedWarsGame(ids(4), 2); UUID u = g3.teams.get(0).members.get(0); g3.tick(400); check("iron + gold generate", g3.resources(u, BedWarsGame.Res.IRON) == 10 && g3.resources(u, BedWarsGame.Res.GOLD) == 2);
        check("global pools", !g3.claimGlobal(u, BedWarsGame.Res.DIAMOND) && g3.resources(u, BedWarsGame.Res.DIAMOND) == 0); g3.tick(200); check("diamond spawns then claimed once", g3.claimGlobal(u, BedWarsGame.Res.DIAMOND) && !g3.claimGlobal(u, BedWarsGame.Res.DIAMOND));
        int iron = g3.resources(u, BedWarsGame.Res.IRON); check("buy deducts exactly", g3.buy(u, "wool") == BedWarsGame.Buy.OK && g3.resources(u, BedWarsGame.Res.IRON) == iron - 4 && g3.purchases(u).get(0).equals("woolx16"));
        check("can't afford / unknown", g3.buy(u, "diamond_armor") == BedWarsGame.Buy.INSUFFICIENT && g3.buy(u, "nothing") == BedWarsGame.Buy.UNKNOWN && g3.resources(u, BedWarsGame.Res.EMERALD) == 0);
        g3.addResources(u, BedWarsGame.Res.DIAMOND, 10); check("upgrades", g3.upgrade(u, "sharpness") == BedWarsGame.Buy.OK && g3.upgrade(u, "sharpness") == BedWarsGame.Buy.MAXED && g3.teams.get(0).sharp == 1 && g3.upgrade(u, "forge") == BedWarsGame.Buy.OK && g3.resources(u, BedWarsGame.Res.DIAMOND) == 5);
        BedWarsGame f1 = new BedWarsGame(ids(2), 1), f2 = new BedWarsGame(ids(2), 1); f2.addResources(f2.teams.get(0).members.get(0), BedWarsGame.Res.DIAMOND, 100); f2.upgrade(f2.teams.get(0).members.get(0), "forge"); f1.tick(400); f2.tick(400);
        check("forge speeds iron", f2.resources(f2.teams.get(0).members.get(0), BedWarsGame.Res.IRON) > f1.resources(f1.teams.get(0).members.get(0), BedWarsGame.Res.IRON));
        // pvp
        ProfileManager pm = new ProfileManager(new FileProfileRepository(Files.createTempDirectory("g"))); EconomyService eco = new EconomyService(pm); PvpService pvp = new PvpService(eco);
        PlayerProfile A = pm.load(UUID.randomUUID(), "A"), B = pm.load(UUID.randomUUID(), "B"); pvp.tag(A.uuid, B.uuid, 0); check("combat tag", pvp.tagged(A.uuid, 14_999) && !pvp.tagged(A.uuid, 15_001));
        pvp.tag(A.uuid, B.uuid, 0); check("combat log punished", pvp.logout(B.uuid, 1000) && !pvp.logout(B.uuid, 1000));
        long r1 = pvp.onKill(A, B, 0), r2 = pvp.onKill(A, B, 0); check("kill rewards + streak", r1 == 60 && r2 == 70 && A.wallet() == 130 && A.get("pvp.kills") == 2 && B.get("pvp.deaths") == 2 && A.get("pvp.streak") == 2);
        pvp.onKill(B, A, 0); check("death resets streak, best kept", A.get("pvp.streak") == 0 && A.get("pvp.best") == 2 && pvp.onKill(A, A, 0) == 0);
        check("leaderboard", PvpService.leaderboard(List.of(A, B), 2).get(0) == A && PvpService.kdr(A) > 0); check("7 arenas", PvpService.Arena.values().length == 7);
        // duels
        Duels d = new Duels(); UUID x = UUID.randomUUID(), y = UUID.randomUUID(); check("elo equal", Math.abs(Duels.expected(1000, 1000) - 0.5) < 1e-9); d.result(x, y); check("elo +16/-16", d.rating(x) == 1016 && d.rating(y) == 984);
        d.result(y, x); check("elo upset moves more", d.rating(y) == 1001 && d.rating(x) == 999); UUID z = UUID.randomUUID(); for (int i = 0; i < 10; i++) d.result(z, UUID.randomUUID());
        d.join(x, 0); d.join(z, 0); check("far ratings don't match immediately", d.findMatch(0).isEmpty()); check("window widens with wait", d.findMatch(60_000).isPresent() && d.waiting() == 0);
        Duels.Match dm = new Duels.Match(x, y, 3); dm.roundWon(x); check("best of 3", dm.winner().isEmpty() && dm.roundWon(x) && dm.winner().get().equals(x) && !dm.roundWon(y) && dm.score().equals("2-0"));
        // instances
        ServerInstance.Registry reg = new ServerInstance.Registry(); long now = 100_000; reg.heartbeat(new ServerInstance("bw-1", ServerInstance.GameType.BEDWARS, "10.0.0.1", 25566, 10, 16, true, now)); reg.heartbeat(new ServerInstance("bw-2", ServerInstance.GameType.BEDWARS, "10.0.0.2", 25566, 2, 16, true, now));
        reg.heartbeat(new ServerInstance("bw-3", ServerInstance.GameType.BEDWARS, "10.0.0.3", 25566, 16, 16, true, now)); reg.heartbeat(new ServerInstance("lobby-1", ServerInstance.GameType.LOBBY, "10.0.0.9", 25565, 0, 100, true, now));
        check("least loaded", reg.pick(ServerInstance.GameType.BEDWARS, now).get().id().equals("bw-2")); check("fill fullest non-full", reg.pickFill(ServerInstance.GameType.BEDWARS, now).get().id().equals("bw-1"));
        check("stale instances skipped", reg.pick(ServerInstance.GameType.BEDWARS, now + 20_000).isEmpty()); check("no instance of type", reg.pick(ServerInstance.GameType.PVP, now).isEmpty()); check("proxy message", ServerInstance.Registry.connectMessage(reg.pick(ServerInstance.GameType.LOBBY, now).get()).equals("CONNECT lobby-1"));
        // arenas
        var arenas = ArenaMaps.pvp(); check("7 pvp arenas, one per type", arenas.size() == 7 && arenas.stream().map(ArenaMaps.PvpArena::type).distinct().count() == 7);
        boolean ok = true, apart = true, spawnsFree = true; for (var ar : arenas) { var apl = ArenaMaps.plan(ar); for (double[] spn : List.of(ar.spawnA(), ar.spawnB())) { int ax = (int) Math.floor(spn[0]), az = (int) Math.floor(spn[2]); spawnsFree &= apl.has(ax, 69, az) && !apl.has(ax, 70, az) && !apl.has(ax, 71, az); }
            apart &= Math.abs(ar.spawnA()[0] - ar.spawnB()[0]) >= 6; } check("pvp spawns stand on floor with headroom", spawnsFree); check("spawns are apart", apart);
        for (int i = 0; i < arenas.size(); i++) for (int j = i + 1; j < arenas.size(); j++) ok &= Math.abs(arenas.get(i).cx() - arenas.get(j).cx()) >= 150; check("arenas don't overlap", ok);
        var sumo = arenas.stream().filter(a1 -> a1.type() == PvpService.Arena.SUMO).findFirst().get(); var sumoPlan = ArenaMaps.plan(sumo); check("sumo: round platform, void around, falling = out", sumoPlan.has(sumo.cx() + 8, 69, sumo.cz()) && !sumoPlan.has(sumo.cx() + 9, 69, sumo.cz()) && ArenaMaps.fellOff(sumo, 64) && !ArenaMaps.fellOff(sumo, 70));
        check("walled arenas have walls, sumo/ffa open", ArenaMaps.plan(arenas.get(0)).has(arenas.get(0).cx() - 15, 70, arenas.get(0).cz()) && !sumoPlan.has(sumo.cx() - 8, 70, sumo.cz()));
        check("kits defined for item-based arenas", ArenaMaps.KITS.get(PvpService.Arena.CLASSIC).contains("diamond_sword") && ArenaMaps.KITS.get(PvpService.Arena.BOXING).isEmpty());
        var isl = ArenaMaps.bedwarsIslands(); var bw = ArenaMaps.bedwarsPlan(); check("8 islands, unique teams matching game colors", isl.size() == 8 && isl.stream().map(ArenaMaps.Island::team).distinct().count() == 8 && isl.get(0).team().equals("RED"));
        boolean iok = true; for (var is : isl) { int sx = (int) Math.floor(is.spawn()[0]), sz = (int) Math.floor(is.spawn()[2]); iok &= bw.has(sx, 69, sz) && !bw.has(sx, 70, sz); iok &= bw.get(is.bedFoot()[0], 70, is.bedFoot()[2]).endsWith("_bed") && bw.get(is.bedHead()[0], 70, is.bedHead()[2]).endsWith("_bed") && bw.has(is.bedFoot()[0], 69, is.bedFoot()[2]);
            iok &= Math.abs(is.bedFoot()[0] - is.bedHead()[0]) + Math.abs(is.bedFoot()[2] - is.bedHead()[2]) == 1; iok &= bw.get(is.gen()[0], is.gen()[1], is.gen()[2]).equals("iron_block"); iok &= Math.abs(Math.hypot(is.cx() - ArenaMaps.BW_X, is.cz() - ArenaMaps.BW_Z) - 60) < 1.5; }
        check("islands: spawn floor, bed pair on island, generator, equal distance to middle", iok);
        boolean sep = true; for (int i = 0; i < 8; i++) for (int j = i + 1; j < 8; j++) sep &= Math.hypot(isl.get(i).cx() - isl.get(j).cx(), isl.get(i).cz() - isl.get(j).cz()) > 2 * ArenaMaps.ISLAND_R + 10; check("islands separated", sep);
        var cnt = bw.countByBlock(); check("middle has 4 diamond + 1 emerald generators", cnt.get("diamond_block") == 4 && cnt.get("emerald_block") == 1 && cnt.get("iron_block") == 8);
        check("team->island spread: 2 teams opposite, 8 teams all", ArenaMaps.islandIndex(0, 2) == 0 && ArenaMaps.islandIndex(1, 2) == 4 && ArenaMaps.islandIndex(5, 8) == 5 && ArenaMaps.islandIndex(3, 4) == 6);
        QueueService q2 = new QueueService(QueueService.DEFAULT_MODES); var mode4 = QueueService.DEFAULT_MODES.stream().filter(m1 -> m1.id().equals("bedwars_4v4")).findFirst().get(); List<UUID> eight = ids(8); QueueService.Match mt = null; for (UUID u8 : eight) { var r8 = q2.join("bedwars_4v4", u8, 0); if (r8.isPresent()) mt = r8.get(); }
        BedWarsGame mg = ArenaMaps.startMatch(mt, mode4); var spw = ArenaMaps.spawns(mg); boolean teamTogether = true; for (var t : mg.teams) for (UUID u8 : t.members) teamTogether &= spw.get(u8) == spw.get(t.members.get(0)); check("queue match -> game -> each team spawns on its own island", spw.size() == 8 && teamTogether && spw.values().stream().distinct().count() == 2);
        System.out.println(fails == 0 ? "ALL GAMES TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
