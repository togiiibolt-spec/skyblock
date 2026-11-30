package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import net.skyblocknet.common.items.*; import java.nio.file.*; import java.util.*; import java.util.concurrent.atomic.*;
public class SkyBlockTests3 {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        ProfileManager pm = new ProfileManager(new FileProfileRepository(Files.createTempDirectory("sb3"))); EconomyService eco = new EconomyService(pm); SkillService sk = new SkillService(eco);
        PlayerProfile A = pm.load(UUID.randomUUID(), "A"), B = pm.load(UUID.randomUUID(), "B"); eco.grant(A, 10_000_000, "t"); eco.grant(B, 100_000, "t");
        // gear
        GearService gs = new GearService(eco); ItemInstance sword = new ItemInstance(ItemRegistry.get("sword_080").get()); double dmg0 = sword.stats().get(Stat.DAMAGE); long c0 = A.wallet();
        check("reforge ok + charged", gs.reforge(A, sword, Reforge.SPICY) == GearService.Result.OK && A.wallet() == c0 - GearService.reforgeCost(sword) && sword.stats().get(Stat.DAMAGE) > dmg0);
        check("armor-only reforge rejected on sword", gs.reforge(A, sword, Reforge.STRONG) == GearService.Result.NOT_APPLICABLE && sword.reforge == Reforge.SPICY);
        check("enchant ok", gs.enchant(A, sword, Enchant.SHARPNESS, 5) == GearService.Result.OK && sword.stats().get(Stat.DAMAGE) >= dmg0 + 25);
        check("enchant rules", gs.enchant(A, sword, Enchant.SHARPNESS, 8) == GearService.Result.TOO_HIGH && gs.enchant(A, sword, Enchant.SHARPNESS, 5) == GearService.Result.NOT_AN_UPGRADE && gs.enchant(A, sword, Enchant.PROTECTION, 1) == GearService.Result.NOT_APPLICABLE);
        PlayerProfile poor = pm.load(UUID.randomUUID(), "poor"); eco.grant(poor, 100, "t");
        check("poor can't enchant, no charge", gs.enchant(poor, new ItemInstance(ItemRegistry.get("sword_001").get()), Enchant.ABYSSAL_EDGE, 5) == GearService.Result.INSUFFICIENT && poor.wallet() == 100);
        check("17 enchants incl 15 required", Enchant.values().length == 17); ItemInstance back = ItemInstance.parse(sword.serialize()).get(); check("item serialize round trip", back.reforge == Reforge.SPICY && back.enchants.get(Enchant.SHARPNESS) == 5 && back.stats().equals(sword.stats()));
        check("10 reforges", Reforge.values().length - 1 == 10);
        // mobs
        QuestService qs = new QuestService(eco, sk); MobService ms = new MobService(eco, sk, qs); Random r = new Random(7); int rare0 = 0, rare1 = 0; var horror = MobCatalog.find("graveyard_horror").get();
        for (int i = 0; i < 20000; i++) { if (MobService.roll(horror, 0, r).containsKey("sword_045")) rare0++; if (MobService.roll(horror, 300, r).containsKey("sword_045")) rare1++; }
        check("magic find boosts rare drops", rare1 > rare0 * 2 && rare0 > 100); check("guaranteed drops unaffected", MobService.roll(MobCatalog.find("zombie").get(), 500, r).containsKey("rotten_flesh"));
        PlayerProfile K = pm.load(UUID.randomUUID(), "K"); long w = K.wallet(); for (int i = 0; i < 20; i++) ms.kill(K, "zombie", 0, r);
        check("kill pays coins/xp/collection/quest", K.wallet() >= w + 100 + 500 && K.get("skill.COMBAT") >= 240 && K.get("coll.rotten_flesh") >= 20 && QuestService.done(K, QuestService.ALL.get(0)) && K.get("stat.kills.zombie") == 20);
        check("unknown mob ignored", ms.kill(K, "nope", 0, r).isEmpty());
        // minions
        MinionStore st = new MinionStore(); PlayerProfile M = pm.load(UUID.randomUUID(), "M"); eco.grant(M, 1_000_000, "t"); var cobble = MinionType.find("cobblestone").get(); boolean lim = true;
        for (int i = 0; i < 5; i++) lim &= st.place(M, cobble, 0, 0) == MinionStore.Result.OK; check("minion limit by island size", lim && st.place(M, cobble, 0, 0) == MinionStore.Result.LIMIT && st.place(M, cobble, 1, 0) == MinionStore.Result.OK);
        long got = st.collect(M, 0, 3_600_000); check("offline collect", got > 100 && M.get("item.cobblestone") == got && M.get("coll.cobblestone") == got);
        int maxT = Collections.maxMinionTier(M, "cobblestone"); boolean ups = true; for (int t = 1; t < maxT; t++) ups &= st.upgrade(M, 1, eco, 0) == MinionStore.Result.OK;
        check("upgrade gated by collection tier", ups && maxT >= 3 && st.of(M.uuid).get(1).tier() == maxT && st.upgrade(M, 1, eco, 0) == MinionStore.Result.LOCKED);
        check("remove returns items", st.remove(M, 2, 3_600_000) == MinionStore.Result.OK && st.of(M.uuid).size() == 5);
        // persistence round trip
        Claims bc = new Claims(), ac = new Claims(); Bazaar bz = new Bazaar(eco, bc); AtomicLong now = new AtomicLong(1000); AuctionHouse ah = new AuctionHouse(eco, ac, now::get); IslandService is = new IslandService();
        PlayerProfile S = pm.load(UUID.randomUUID(), "S"), Bu = pm.load(UUID.randomUUID(), "Bu"); eco.grant(Bu, 100_000, "t"); S.add("item.coal", 50); S.add("item.sword_010", 1); bz.placeSellOffer(S, "coal", 50, 100);
        long aid = ah.create(S, "sword_010", 1, 7000, true, 60_000); ac.addCoins(S.uuid, 77); bc.addItem(Bu.uuid, "coal", 3); var isl = is.create(S.uuid).get(); is.addMember(S.uuid, Bu.uuid); st.place(S, cobble, 0, 0);
        Path f = Files.createTempFile("ws", ".txt"); new WorldState(bz, bc, ah, ac, is, st).save(f);
        Claims bc2 = new Claims(), ac2 = new Claims(); Bazaar bz2 = new Bazaar(eco, bc2); AuctionHouse ah2 = new AuctionHouse(eco, ac2, now::get); IslandService is2 = new IslandService(); MinionStore st2 = new MinionStore(); new WorldState(bz2, bc2, ah2, ac2, is2, st2).load(f);
        check("restored bazaar order fills", bz2.instantBuy(Bu, "coal", 10) == Bazaar.Result.OK && Bu.get("item.coal") == 10 && bc2.pendingCoins(S.uuid) == 1000);
        check("restored auction buyable", ah2.buyNow(Bu, aid) == AuctionHouse.Result.OK && Bu.get("item.sword_010") == 1); check("restored claims", ac2.pendingCoins(S.uuid) == 7077 && bc2.pendingItems(Bu.uuid).get("coal") == 3);
        check("restored island", is2.of(Bu.uuid).get().owner.equals(S.uuid) && is2.of(S.uuid).get().slot == isl.slot && is2.create(UUID.randomUUID()).get().slot != isl.slot); check("restored minions", st2.of(S.uuid).size() == 1);
        // menus
        TestFake fk = new TestFake(); TradeHub th = new TradeHub(pm, eco); PartyService ps = new PartyService(); Menus main = new Menus(pm, eco, bz2, fk);
        MoreMenus mm = new MoreMenus(pm, eco, ah2, st2, is2, ps, th, fk, main::main, () -> now.get());
        PlayerProfile Z = pm.load(UUID.randomUUID(), "Z"); eco.grant(Z, 50_000, "t"); S.add("item.sword_020", 1); long a2 = ah2.create(S, "sword_020", 1, 9000, true, 600_000);
        fk.openMenu(Z.uuid, mm.auctions(Z, 0)); int slot = fk.perPlayer.get(Z.uuid).slots().entrySet().stream().filter(e -> e.getValue().lore().stream().anyMatch(l -> l.contains("Click to buy"))).findFirst().get().getKey();
        fk.click(Z.uuid, slot); check("AH menu BIN buy works", Z.get("item.sword_020") == 1 && Z.wallet() == 41_000); fk.click(Z.uuid, 50); check("AH claim button", fk.msgs.get(fk.msgs.size() - 1).contains("Claimed"));
        PlayerProfile E = pm.load(UUID.randomUUID(), "E"); st2.place(E, cobble, 0, 0); eco.grant(E, 100_000, "t"); fk.openMenu(E.uuid, mm.minionList(E)); fk.click(E.uuid, 10); now.addAndGet(3_600_000); fk.click(E.uuid, 21);
        check("minion menu collect", E.get("item.cobblestone") > 100); fk.click(E.uuid, 22); check("minion menu upgrade says why when locked/ok", fk.msgs.get(fk.msgs.size() - 1).contains("Upgraded") || fk.msgs.get(fk.msgs.size() - 1).contains("Cannot upgrade"));
        // player menu
        is2.create(Z.uuid); fk.openMenu(E.uuid, mm.playerMenu(E, Z.uuid)); fk.click(E.uuid, 10); check("visit island teleports", fk.tps.size() == 1 && fk.tps.get(0).startsWith("islands@"));
        fk.openMenu(E.uuid, mm.playerMenu(E, Z.uuid)); long ez = Z.wallet(); fk.click(E.uuid, 14); check("send coins", Z.wallet() == ez + 1000);
        fk.click(E.uuid, 15); check("ignore toggles", mm.isIgnoring(E, Z.uuid)); fk.click(E.uuid, 15); check("unignore", !mm.isIgnoring(E, Z.uuid));
        fk.click(E.uuid, 16); check("report recorded", Z.get("reports.received") == 1);
        // trade through menus
        fk.openMenu(E.uuid, mm.playerMenu(E, Z.uuid)); fk.click(E.uuid, 11); fk.openMenu(Z.uuid, mm.tradeRequest(Z)); fk.click(Z.uuid, 11); check("trade GUI opens for both", fk.perPlayer.get(Z.uuid).title().contains("Trading") && fk.perPlayer.get(E.uuid).title().contains("Trading"));
        long e0 = E.wallet(), z0 = Z.wallet(); fk.click(E.uuid, 10); fk.click(Z.uuid, 22); fk.click(E.uuid, 22); check("trade confirm via GUI", E.wallet() == e0 - 1000 && Z.wallet() == z0 + 1000);
        fk.openMenu(E.uuid, mm.playerMenu(E, Z.uuid)); fk.click(E.uuid, 11); fk.openMenu(Z.uuid, mm.tradeRequest(Z)); fk.click(Z.uuid, 11); long e1 = E.wallet(); fk.click(E.uuid, 10); th.end(Z.uuid);
        check("disconnect mid-trade refunds", E.wallet() == e1 && th.session(E.uuid).isEmpty());
        NpcActions na = new NpcActions(pm, main, fk).withMore(mm); na.interact(E.uuid, NpcRegistry.Type.AUCTION_HOUSE); check("AH NPC opens auctions", fk.perPlayer.get(E.uuid).title().contains("Auction House"));
        na.interact(E.uuid, NpcRegistry.Type.MINIONS); check("minion NPC opens minions", fk.perPlayer.get(E.uuid).title().contains("Minions")); na.playerClick(E.uuid, Z.uuid); check("right-click player opens menu", fk.perPlayer.get(E.uuid).title().contains("Z"));
        int before = fk.perPlayer.size(); na.playerClick(E.uuid, E.uuid); check("can't open menu on yourself", fk.perPlayer.size() == before && fk.perPlayer.get(E.uuid).title().contains("Z"));
        System.out.println(fails == 0 ? "ALL SKYBLOCK3 TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
