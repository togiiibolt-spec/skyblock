package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.platform.PlatformAdapter.*; import net.skyblocknet.common.profile.*; import java.util.*; import java.util.function.*;
/** Auction House, minion, player-interaction and trade menus. Every button acts for real or says it is not implemented. */
public final class MoreMenus {
    private final ProfileManager pm; private final EconomyService eco; private final AuctionHouse ah; private final MinionStore minions; private final IslandService islands; private final PartyService parties;
    private final TradeHub trades; private final PlatformAdapter plat; private final Function<PlayerProfile, MenuView> mainMenu; private final LongSupplier clock;
    public interface LongSupplier { long now(); }
    public MoreMenus(ProfileManager pm, EconomyService eco, AuctionHouse ah, MinionStore ms, IslandService is, PartyService ps, TradeHub th, PlatformAdapter plat, Function<PlayerProfile, MenuView> mainMenu, LongSupplier clock) {
        this.pm = pm; this.eco = eco; this.ah = ah; minions = ms; islands = is; parties = ps; trades = th; this.plat = plat; this.mainMenu = mainMenu; this.clock = clock; }
    private static Slot s(String icon, String name, List<String> lore, Consumer<UUID> c) { return new Slot(icon, name, lore, c); }
    private Consumer<UUID> go(Function<PlayerProfile, MenuView> f) { return u -> pm.get(u).ifPresent(p -> plat.openMenu(u, f.apply(p))); }
    private Slot close() { return s("barrier", "§cClose", List.of(), u -> plat.openMenu(u, null)); }
    private Slot back(Function<PlayerProfile, MenuView> f) { return s("arrow", "§aGo Back", List.of(), go(f)); }
    private static String c(long n) { return String.format("%,d", n); }

    // ---- Auction House ----
    public MenuView auctions(PlayerProfile p, int page) { Map<Integer, Slot> m = new LinkedHashMap<>(); List<AuctionHouse.Auction> all = ah.search(null, "ending"); int per = 28, pages = Math.max(1, (all.size() + per - 1) / per); page = Math.max(0, Math.min(page, pages - 1)); int slot = 10;
        for (int k = page * per; k < Math.min(all.size(), (page + 1) * per); k++) { AuctionHouse.Auction a = all.get(k); if (slot % 9 == 8) slot += 2; final long id = a.id; long mins = Math.max(0, (a.endTime - clock.now()) / 60000);
            String name = ItemRegistry.get(a.item).map(d -> d.displayName()).orElse("§f" + a.item);
            List<String> lore = new ArrayList<>(List.of("§7Quantity: §e" + a.qty, a.bin ? "§7Buy it now: §6" + c(a.startPrice) : "§7Next bid: §6" + c(AuctionHouse.minNextBid(a)), "§7Ends in: §e" + mins + "m", a.bin ? "§eClick to buy" : "§eClick to bid"));
            final int pg = page; m.put(slot++, s("paper", name, lore, u -> pm.get(u).ifPresent(pp -> { AuctionHouse.Result r = a.bin ? ah.buyNow(pp, id) : ah.bid(pp, id, AuctionHouse.minNextBid(a));
                plat.message(u, r == AuctionHouse.Result.OK ? "§aSuccess!" : "§cFailed: " + r); plat.openMenu(u, auctions(pp, pg)); }))); }
        final int pg = page; if (page > 0) m.put(45, s("arrow", "§aPrevious Page", List.of(), go(pp -> auctions(pp, pg - 1)))); if (page < pages - 1) m.put(53, s("arrow", "§aNext Page", List.of(), go(pp -> auctions(pp, pg + 1))));
        long owed = ah.claims().pendingCoins(p.uuid), items = ah.claims().pendingItems(p.uuid).values().stream().mapToLong(Long::longValue).sum();
        m.put(50, s("chest", "§aClaim", List.of("§7Coins: §6" + c(owed), "§7Items: §e" + items), u -> pm.get(u).ifPresent(pp -> { long got = ah.claims().claim(pp, eco); plat.message(u, "§aClaimed " + c(got) + " coins and items."); plat.openMenu(u, auctions(pp, pg)); })));
        m.put(48, back(mainMenu)); m.put(49, close()); return new MenuView("§8Auction House (" + (page + 1) + "/" + pages + ")", 6, m); }

    // ---- Minions ----
    public MenuView minionList(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); List<Minion> l = minions.of(p.uuid); int i = 10; long now = clock.now();
        for (int k = 0; k < l.size() && i < 44; k++) { Minion mn = l.get(k); if (i % 9 == 8) i += 2; mn.update(now); final int idx = k;
            m.put(i++, s("armor_stand", "§a" + mn.type.name() + " Minion " + mn.tier(), List.of("§7Stored: §e" + mn.stored() + "/" + mn.capacity(), "§eClick to open"), go(pp -> minionDetail(pp, idx)))); }
        if (l.isEmpty()) m.put(22, s("barrier", "§7No minions placed", List.of("§7Obtain minions and place them on your island."), u -> {}));
        m.put(48, back(mainMenu)); m.put(49, close()); return new MenuView("§8Minions (" + l.size() + "/" + MinionStore.maxMinions(islands.of(p.uuid).map(x -> x.sizeLevel).orElse(0)) + ")", 6, m); }
    public MenuView minionDetail(PlayerProfile p, int idx) { Map<Integer, Slot> m = new LinkedHashMap<>(); List<Minion> l = minions.of(p.uuid); if (idx < 0 || idx >= l.size()) return minionList(p); Minion mn = l.get(idx); mn.update(clock.now());
        m.put(13, s("armor_stand", "§a" + mn.type.name() + " Minion", List.of("§7Tier: §e" + mn.tier(), "§7One item every §e" + String.format("%.1f", mn.secondsPerItem()) + "s", "§7Stored: §e" + mn.stored() + "/" + mn.capacity()), u -> {}));
        m.put(21, s("hopper", "§aCollect Items", List.of("§7Stored: §e" + mn.stored()), u -> pm.get(u).ifPresent(pp -> { long n = minions.collect(pp, idx, clock.now()); plat.message(u, "§aCollected " + n + "x " + mn.type.item()); plat.openMenu(u, minionDetail(pp, idx)); })));
        m.put(22, s("anvil", "§aUpgrade", List.of(mn.tier() >= Minion.MAX_TIER ? "§7Max tier" : "§7Cost: §6" + c(MinionStore.upgradeCost(mn.tier())), "§7Needs collection tier for " + mn.type.item()), u -> pm.get(u).ifPresent(pp -> {
            MinionStore.Result r = minions.upgrade(pp, idx, eco, clock.now()); plat.message(u, r == MinionStore.Result.OK ? "§aUpgraded!" : "§cCannot upgrade: " + r); plat.openMenu(u, minionDetail(pp, idx)); })));
        m.put(23, s("tnt", "§cPick Up Minion", List.of("§7Returns stored items first"), u -> pm.get(u).ifPresent(pp -> { minions.remove(pp, idx, clock.now()); plat.message(u, "§aMinion removed."); plat.openMenu(u, minionList(pp)); })));
        m.put(48, back(this::minionList)); m.put(49, close()); return new MenuView("§8" + mn.type.name() + " Minion", 6, m); }

    // ---- Right-click player menu ----
    public MenuView playerMenu(PlayerProfile viewer, UUID targetId) { Map<Integer, Slot> m = new LinkedHashMap<>(); Optional<PlayerProfile> tOpt = pm.get(targetId); if (tOpt.isEmpty()) return new MenuView("§8Player", 3, Map.of(13, close()));
        PlayerProfile t = tOpt.get(); int lvl = Arrays.stream(Skill.values()).mapToInt(sk -> SkillService.level(t, sk)).sum() / Skill.values().length;
        m.put(4, s("player_head", "§a" + t.name(), List.of("§7Skill average: §e" + lvl, "§7Coins: §6" + c(t.wallet())), u -> {}));
        m.put(10, s("grass_block", "§aVisit Island", List.of(), u -> { if (!islands.canVisit(u, targetId)) { plat.message(u, "§cThey have no island or visitors are not allowed."); return; }
            var i = islands.of(targetId).get(); double[] sp = IslandTemplate.spawn(i.originX(), i.originZ()); plat.teleport(u, "islands", sp[0], sp[1], sp[2]); plat.message(u, "§aVisiting " + t.name() + "'s island."); plat.openMenu(u, null); }));
        m.put(11, s("emerald", "§aTrade", List.of("§7Send a trade request"), u -> { boolean ok = trades.request(u, targetId); plat.message(u, ok ? "§aTrade request sent." : "§cCannot trade right now."); if (ok) { plat.message(targetId, "§e" + viewer.name() + " wants to trade. Open the SkyBlock menu to accept."); } plat.openMenu(u, null); }));
        m.put(12, s("book", "§aView Profile", List.of(), u -> plat.openMenu(u, new Menus(pm, eco, new Bazaar(eco, new Claims()), plat).profile(t))));
        m.put(13, s("cake", "§aParty Invite", List.of(), u -> { parties.create(u); boolean ok = parties.invite(u, targetId); plat.message(u, ok ? "§aParty invite sent." : "§cCannot invite."); if (ok) plat.message(targetId, "§e" + viewer.name() + " invited you to a party."); plat.openMenu(u, null); }));
        m.put(14, s("gold_nugget", "§aSend 1,000 Coins", List.of("§7Wallet: §6" + c(viewer.wallet())), u -> pm.get(u).ifPresent(pp -> { EconomyService.Result r = eco.transfer(pp, t, 1000); plat.message(u, r == EconomyService.Result.OK ? "§aSent 1,000 coins." : "§cFailed: " + r); plat.openMenu(u, playerMenu(pp, targetId)); })));
        boolean ign = viewer.get("ignore." + targetId) > 0;
        m.put(15, s("barrier", ign ? "§aUnignore" : "§cIgnore", List.of(), u -> pm.get(u).ifPresent(pp -> { synchronized (pp) { if (pp.get("ignore." + targetId) > 0) pp.take("ignore." + targetId, 1); else pp.add("ignore." + targetId, 1); } plat.openMenu(u, playerMenu(pp, targetId)); })));
        m.put(16, s("writable_book", "§eReport", List.of(), u -> { t.add("reports.received", 1); plat.message(u, "§aReport submitted to staff."); plat.openMenu(u, null); }));
        m.put(22, close()); return new MenuView("§8" + t.name(), 3, m); }
    public boolean isIgnoring(PlayerProfile p, UUID other) { return p.get("ignore." + other) > 0; }

    // ---- Trade ----
    public MenuView tradeRequest(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); Optional<UUID> from = trades.pendingFor(p.uuid); if (from.isEmpty()) return new MenuView("§8Trade", 3, Map.of(13, s("paper", "§7No pending requests", List.of(), u -> {}), 22, close()));
        String n = pm.get(from.get()).map(PlayerProfile::name).orElse("?");
        m.put(11, s("lime_dye", "§aAccept trade with " + n, List.of(), u -> { var sess = trades.accept(u); if (sess.isPresent()) { pm.get(u).ifPresent(pp -> plat.openMenu(u, tradeMenu(pp))); pm.get(from.get()).ifPresent(fp -> plat.openMenu(from.get(), tradeMenu(fp))); } else plat.message(u, "§cTrade no longer available."); }));
        m.put(15, s("red_dye", "§cDecline", List.of(), u -> { trades.decline(u); plat.openMenu(u, null); })); m.put(22, close()); return new MenuView("§8Trade Request", 3, m); }
    public MenuView tradeMenu(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); Optional<TradeSession> so = trades.session(p.uuid); if (so.isEmpty()) return new MenuView("§8Trade", 3, Map.of(13, close())); TradeSession sess = so.get(); UUID other = trades.partner(p.uuid, sess);
        PlayerProfile o = other == null ? p : pm.get(other).orElse(p);
        List<String> mine = new ArrayList<>(List.of("§7Coins: §6" + c(sess.offeredCoins(p)))); sess.offeredItems(p).forEach((k, v) -> mine.add("§7" + v + "x " + k)); m.put(0, s("player_head", "§aYour offer", mine, u -> {}));
        List<String> theirs = new ArrayList<>(List.of("§7Coins: §6" + c(sess.offeredCoins(o)))); sess.offeredItems(o).forEach((k, v) -> theirs.add("§7" + v + "x " + k)); m.put(8, s("player_head", "§a" + o.name() + "'s offer", theirs, u -> {}));
        Runnable refresh = () -> { pm.get(p.uuid).ifPresent(pp -> plat.openMenu(p.uuid, tradeMenu(pp))); if (other != null) pm.get(other).ifPresent(op -> plat.openMenu(other, tradeMenu(op))); };
        m.put(10, s("gold_nugget", "§6Add 1,000 coins", List.of(), u -> { if (!sess.addCoins(p, 1000)) plat.message(u, "§cNot enough coins."); refresh.run(); }));
        m.put(11, s("gold_ingot", "§6Add 100,000 coins", List.of(), u -> { if (!sess.addCoins(p, 100_000)) plat.message(u, "§cNot enough coins."); refresh.run(); }));
        int slot = 19; for (var e : p.snapshot().entrySet()) if (e.getKey().startsWith("item.") && e.getValue() > 0 && slot < 26) { String item = e.getKey().substring(5);
            m.put(slot++, s("paper", "§aAdd 1x " + item, List.of("§7You have " + e.getValue()), u -> { if (!sess.addItem(p, item, 1)) plat.message(u, "§cCannot add."); refresh.run(); })); }
        m.put(22, s("lime_wool", "§a§lCONFIRM", List.of("§7Both players must confirm"), u -> { boolean done = sess.confirm(p); if (done) { trades.finished(sess); plat.message(u, "§aTrade complete!"); if (other != null) plat.message(other, "§aTrade complete!"); plat.openMenu(u, null); if (other != null) plat.openMenu(other, null); } else refresh.run(); }));
        m.put(23, s("red_wool", "§c§lCANCEL", List.of(), u -> { trades.end(u); plat.message(u, "§cTrade cancelled."); if (other != null) { plat.message(other, "§cTrade cancelled."); plat.openMenu(other, null); } plat.openMenu(u, null); }));
        return new MenuView("§8Trading with " + o.name(), 3, m); }
}
