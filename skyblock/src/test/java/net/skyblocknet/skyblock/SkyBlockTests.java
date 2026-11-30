package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import net.skyblocknet.common.items.*; import java.nio.file.*; import java.util.*; import java.util.concurrent.atomic.*;
public class SkyBlockTests {
    static int fails; static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        ProfileManager pm = new ProfileManager(new FileProfileRepository(Files.createTempDirectory("sb"))); EconomyService eco = new EconomyService(pm);
        PlayerProfile A = pm.load(UUID.randomUUID(), "A"), B = pm.load(UUID.randomUUID(), "B"); eco.grant(A, 1_000_000, "t"); eco.grant(B, 1_000_000, "t");
        // items
        check("100 swords", ItemRegistry.swords().size() == 100);
        check("400 armor pieces", ItemRegistry.all().stream().filter(d -> d.type().equals("armor")).count() == 400);
        check("unique names", ItemRegistry.all().stream().map(ItemDefinition::name).distinct().count() == 500);
        check("all 7 rarities", ItemRegistry.all().stream().map(ItemDefinition::rarity).distinct().count() == 7);
        check("38 minion types", MinionType.ALL.size() == 38 && MinionType.ALL.stream().allMatch(t -> Collections.IDS.contains(t.item())));
        // skills + collections
        int g = new SkillService(eco).addXp(A, Skill.MINING, 5000); long coinsBefore = A.wallet();
        check("skill levels", g == SkillService.levelOf(Skill.MINING, 5000) && g > 3);
        check("skill maxes", SkillService.levelOf(Skill.COMBAT, Long.MAX_VALUE / 2) == 60 && SkillService.levelOf(Skill.TAMING, Long.MAX_VALUE / 2) == 50);
        check("collection tiers", Collections.add(A, "cobblestone", 120) == 2 && Collections.tier(A, "cobblestone") == 2 && Collections.add(A, "bogus", 5) == 0);
        check("minion tier gate", Collections.maxMinionTier(A, "cobblestone") == 4);
        // minion offline production
        Minion m = new Minion(MinionType.find("cobblestone").get(), 0); long made = m.update(3_600_000);
        check("minion 1h", made == (long) (3600 / m.secondsPerItem()) && m.stored() == made);
        long cap = m.capacity(); m.update(10_000_000_000L); check("minion capped", m.stored() == cap);
        check("minion take", m.takeAll() == cap && m.stored() == 0 && m.upgrade(5) && m.tier() == 2);
        // bazaar
        Claims cl = new Claims(); Bazaar bz = new Bazaar(eco, cl); A.add("item.diamond", 100);
        check("sell offer escrows", bz.placeSellOffer(A, "diamond", 40, 200) == Bazaar.Result.OK && A.get("item.diamond") == 60);
        long bBefore = B.wallet(); check("instant buy", bz.instantBuy(B, "diamond", 10) == Bazaar.Result.OK && B.get("item.diamond") == 10 && B.wallet() == bBefore - 2000);
        check("no liquidity", bz.instantBuy(B, "diamond", 31) == Bazaar.Result.NO_LIQUIDITY && B.wallet() == bBefore - 2000);
        check("seller paid via claim", cl.pendingCoins(A.uuid) == 2000);
        check("buy order matches resting offer at offer price", bz.placeBuyOrder(B, "diamond", 5, 300) == Bazaar.Result.OK && B.get("item.diamond") == 10 && cl.pendingItems(B.uuid).get("diamond") == 5 && cl.pendingCoins(B.uuid) == 500);
        long total0 = A.wallet() + B.wallet() + cl.pendingCoins(A.uuid) + cl.pendingCoins(B.uuid);
        long aw = A.wallet(); long got = cl.claim(A, eco); check("claim pays exactly what was owed", got == 3000); check("claim credited wallet", A.wallet() == aw + got); long again = cl.claim(A, eco); check("second claim empty", again == 0);
        check("invalid qty/price", bz.placeBuyOrder(B, "diamond", 0, 5) == Bazaar.Result.INVALID && bz.placeBuyOrder(B, "diamond", Long.MAX_VALUE, Long.MAX_VALUE) == Bazaar.Result.INVALID);
        check("unknown product", bz.instantBuy(B, "dirt", 1) == Bazaar.Result.UNKNOWN_PRODUCT);
        // cancel refunds escrow, no dupes
        PlayerProfile C = pm.load(UUID.randomUUID(), "C"); C.add("item.coal", 10); bz.placeSellOffer(C, "coal", 10, 5);
        long oid = 0; for (long i = 1; i < 100; i++) if (bz.cancel(B, i) == Bazaar.Result.NOT_FOUND && bz.cancel(C, i) == Bazaar.Result.OK) { oid = i; break; }
        check("cancel returns items once", oid > 0 && cl.pendingItems(C.uuid).get("coal") == 10 && bz.cancel(C, oid) == Bazaar.Result.NOT_FOUND);
        // auction
        AtomicLong now = new AtomicLong(1000); AuctionHouse ah = new AuctionHouse(eco, new Claims(), now::get);
        PlayerProfile S = pm.load(UUID.randomUUID(), "S"); S.add("item.sword_050", 1);
        long id = ah.create(S, "sword_050", 1, 5000, true, 60_000); check("list takes item", id > 0 && S.get("item.sword_050") == 0);
        check("no self buy", ah.buyNow(S, id) == AuctionHouse.Result.OWN_AUCTION);
        long bw = B.wallet(); check("BIN buy", ah.buyNow(B, id) == AuctionHouse.Result.OK && B.get("item.sword_050") == 1 && B.wallet() == bw - 5000);
        check("no double buy", ah.buyNow(A, id) == AuctionHouse.Result.NOT_FOUND);
        S.add("item.diamond", 2); long b2 = ah.create(S, "diamond", 2, 1000, false, 10_000);
        check("bid", ah.bid(A, b2, 1000) == AuctionHouse.Result.OK && ah.bid(B, b2, 1010) == AuctionHouse.Result.BID_TOO_LOW && ah.bid(B, b2, 1050) == AuctionHouse.Result.OK);
        check("outbid refunded", ah.claims().pendingCoins(A.uuid) == 1000);
        check("cancel blocked w/ bids", ah.cancel(S, b2) == AuctionHouse.Result.HAS_BIDS);
        now.set(20_000); ah.settleExpired(); check("winner gets item, seller coins", ah.claims().pendingItems(B.uuid).get("diamond") == 2 && ah.claims().pendingCoins(S.uuid) >= 1050 + 5000);
        check("ended rejects bids", ah.bid(A, b2, 5000) == AuctionHouse.Result.NOT_FOUND);
        S.add("item.sword_050", 1); long b3 = ah.create(S, "sword_050", 1, 1, true, 5); now.set(50_000); ah.settleExpired(); check("unsold returns item", ah.claims().pendingItems(S.uuid).getOrDefault("sword_050", 0L) == 1 && b3 > 0);
        // islands
        IslandService is = new IslandService(); UUID o = UUID.randomUUID(), v = UUID.randomUUID(), w = UUID.randomUUID();
        var i1 = is.create(o).get(); var i2 = is.create(v).get();
        check("islands don't overlap", i1.originX() != i2.originX() || i1.originZ() != i2.originZ());
        check("one island each", is.create(o).isEmpty()); check("member", is.addMember(o, w) && is.of(w).get() == i1 && is.create(w).isEmpty());
        is.setVisitors(o, false); check("visit rules", !is.canVisit(v, o) && is.canVisit(w, o) && is.canVisit(o, o)); check("kick", is.kick(o, w) && is.of(w).isEmpty());
        // profile persistence of kv
        PlayerProfile re = PlayerProfile.deserialize(A.serialize()); check("kv persistence", re.get("skill.MINING") == 5000 && re.get("coll.cobblestone") == 120 && re.get("item.diamond") == 60);
        System.out.println(fails == 0 ? "ALL SKYBLOCK TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
