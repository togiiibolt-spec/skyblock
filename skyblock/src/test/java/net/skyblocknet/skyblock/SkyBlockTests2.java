package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.ItemDefinition; import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.profile.*; import java.nio.file.*; import java.util.*;
public class SkyBlockTests2 {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static class Fake implements PlatformAdapter { MenuView last; List<String> msgs = new ArrayList<>(); List<UUID> spawned = new ArrayList<>(), removed = new ArrayList<>();
        public String minecraftVersion() { return "fake"; } public void openMenu(UUID p, MenuView m) { last = m; } public void giveItem(UUID p, ItemDefinition i, int c) {}
        public void teleport(UUID p, String w, double x, double y, double z) {} public void message(UUID p, String t) { msgs.add(t); }
        public UUID spawnNpc(String w, double x, double y, double z, String n, List<String> h) { UUID u = UUID.randomUUID(); spawned.add(u); return u; } public void removeNpc(UUID n) { removed.add(n); }
        public void runRepeating(Runnable r, int t) {} public boolean hasPermission(UUID p, String n) { return false; }
        void click(int slot, UUID who) { last.slots().get(slot).onClick().accept(who); } }
    public static void main(String[] a) throws Exception {
        ProfileManager pm = new ProfileManager(new FileProfileRepository(Files.createTempDirectory("sb2"))); EconomyService eco = new EconomyService(pm); SkillService sk = new SkillService(eco);
        PlayerProfile A = pm.load(UUID.randomUUID(), "A"), B = pm.load(UUID.randomUUID(), "B"); eco.grant(A, 10_000, "t"); eco.grant(B, 10_000, "t");
        // trade
        A.add("item.diamond", 10); TradeSession t = new TradeSession(A, B, eco);
        check("trade add", t.addItem(A, "diamond", 4) && t.addCoins(B, 1000) && A.get("item.diamond") == 6 && B.wallet() == 9000);
        check("can't offer what you lack", !t.addItem(A, "diamond", 7) && !t.addCoins(B, 99_999));
        t.confirm(A); t.addCoins(B, 1); check("change resets confirms", !t.confirm(B) && t.state() == TradeSession.State.OPEN);
        long total = A.wallet() + B.wallet(); check("both confirm completes", t.confirm(A) && t.state() == TradeSession.State.COMPLETED && B.get("item.diamond") == 4 && A.wallet() == 10_000 + 1001 && B.wallet() == 10_000 - 1001);
        check("no re-complete / re-cancel dupes", !t.confirm(A) && B.get("item.diamond") == 4); t.cancel(); check("cancel after complete is no-op", B.get("item.diamond") == 4 && A.wallet() == 11_001);
        TradeSession t2 = new TradeSession(A, B, eco); t2.addItem(B, "diamond", 2); t2.addCoins(A, 500); t2.cancel();
        check("disconnect cancel refunds all", B.get("item.diamond") == 4 && A.wallet() == 11_001 && !t2.addItem(B, "diamond", 1));
        // quests
        QuestService qs = new QuestService(eco, sk); long w0 = A.wallet(); List<QuestService.Quest> c1 = qs.event(A, "KILL", "zombie", 19);
        check("quest progress", c1.isEmpty() && QuestService.progress(A, QuestService.ALL.get(0)) == 19);
        check("quest completes once", qs.event(A, "KILL", "zombie", 1).size() == 1 && qs.event(A, "KILL", "zombie", 50).isEmpty() && A.wallet() >= w0 + 500 && A.get("skill.COMBAT") == 150);
        check("quest item reward", qs.event(A, "DUNGEON", "enter", 1).size() == 1 && A.get("item.sword_000") == 1);
        // party + dungeon
        PartyService ps = new PartyService(); UUID l = UUID.randomUUID(), m1 = UUID.randomUUID(), m2 = UUID.randomUUID(); ps.create(l);
        check("party invite/accept", ps.invite(l, m1) && ps.accept(m1) && !ps.invite(m1, m2) && ps.of(m1).get().members.size() == 2);
        ps.leave(l); check("leader passes on leave", ps.of(m1).get().leader.equals(m1));
        DungeonRun d = new DungeonRun(3, List.of(A.uuid, B.uuid), 42);
        check("boss locked until rooms cleared", !d.hitBoss(10)); for (int i = 0; i < d.totalRooms; i++) d.clearRoom(); for (int i = 0; i < d.totalSecrets + 3; i++) d.findSecret();
        check("boss phase", d.state() == DungeonRun.State.BOSS && d.hitBoss(d.bossHp()) && d.state() == DungeonRun.State.COMPLETE && d.score() == 300 && d.rank().equals("S+"));
        Map<UUID, PlayerProfile> prof = Map.of(A.uuid, A, B.uuid, B); check("payout once", d.payout(prof, eco) && A.get("dungeon.xp") == 3 * 300 * 2 && !d.payout(prof, eco) && A.get("dungeon.xp") == 1800);
        DungeonRun f = new DungeonRun(1, List.of(A.uuid), 1); f.playerDied(A.uuid); check("wipe fails run", f.state() == DungeonRun.State.FAILED && f.score() == 0);
        // hub
        check("20 areas", HubMap.AREAS.size() == 20); check("end reachable from hub by portals", HubMap.reachable("hub").containsAll(HubMap.AREAS.stream().map(HubMap.Area::id).toList()));
        check("chain coal->gold->deep->diamond->obsidian", HubMap.reachable("coal_mine").contains("obsidian_sanctuary") && HubMap.area("pigmans_den").isPresent());
        // npc
        Fake fk = new Fake(); NpcRegistry nr = new NpcRegistry(); List<String> errs = nr.load("# lobby\nSKYBLOCK|lobby|0|65|0\nBEDWARS|lobby|4|65|0\nbazaar|hub|10|70|10\nBOGUS|hub|1|1|1\nBANK|hub|x|1|1\n");
        check("npc config parse + errors reported", nr.spawns().size() == 3 && errs.size() == 2);
        check("npc spawn/respawn no leaks", nr.spawnAll(fk) == 3 && nr.spawnAll(fk) == 3 && fk.removed.size() == 3 && nr.typeOf(fk.spawned.get(3)).get() == NpcRegistry.Type.SKYBLOCK && NpcRegistry.Type.values().length == 19);
        // menus via simulated clicks
        Claims cl = new Claims(); Bazaar bz = new Bazaar(eco, cl); Menus mn = new Menus(pm, eco, bz, fk); PlayerProfile P = pm.load(UUID.randomUUID(), "P"); eco.grant(P, 1000, "t");
        fk.last = mn.main(P); fk.click(14, P.uuid); check("main->bank opens bank", fk.last.title().equals("§8Bank"));
        fk.click(10, P.uuid); check("bank deposit all button works", P.wallet() == 0 && P.bank() == 1000 && fk.last.title().equals("§8Bank"));
        fk.click(11, P.uuid); check("bank deposit half w/ empty wallet is rejected not faked", P.bank() == 1000);
        fk.click(16, P.uuid); check("withdraw half", P.bank() == 500 && P.wallet() == 500); fk.click(48, P.uuid); check("back button", fk.last.title().equals("§8SkyBlock Menu"));
        fk.click(19, P.uuid); check("unimplemented button says so", fk.msgs.get(fk.msgs.size() - 1).contains("not implemented"));
        fk.last = mn.collections(P, 0); check("collections paginated", fk.last.slots().containsKey(53) && !fk.last.slots().containsKey(45)); fk.click(53, P.uuid); check("next page", fk.last.title().contains("2/2") && fk.last.slots().containsKey(45));
        PlayerProfile S = pm.load(UUID.randomUUID(), "S"); S.add("item.wheat", 5); bz.placeSellOffer(S, "wheat", 5, 10);
        fk.last = mn.bazaarProducts(P, "Farming"); int ws = -1; for (var e : fk.last.slots().entrySet()) if (e.getValue().name().equals("§awheat")) ws = e.getKey();
        fk.click(ws, P.uuid); check("bazaar buy button", P.get("item.wheat") == 1 && P.wallet() == 490);
        fk.last = mn.skills(P); check("skills menu lists 8", fk.last.slots().values().stream().filter(x -> x.icon().equals("experience_bottle")).count() == 8);
        NpcActions na = new NpcActions(pm, mn, fk); fk.msgs.clear();
        na.interact(P.uuid, NpcRegistry.Type.BANK); check("bank NPC opens bank", fk.last.title().equals("\u00a78Bank"));
        na.interact(P.uuid, NpcRegistry.Type.BAZAAR); check("bazaar NPC opens bazaar", fk.last.title().equals("\u00a78Bazaar"));
        na.interact(P.uuid, NpcRegistry.Type.STORAGE); check("unbuilt NPC says not implemented", fk.msgs.get(0).contains("not implemented"));
        na.gameMenuItem(P.uuid); check("game menu item", fk.last.title().equals("\u00a78Game Menu"));
        fk.click(11, P.uuid); check("SkyBlock button teleports to hub, closes menu", fk.last == null && fk.msgs.get(fk.msgs.size() - 1).contains("Warping"));
        System.out.println(fails == 0 ? "ALL SKYBLOCK2 TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
