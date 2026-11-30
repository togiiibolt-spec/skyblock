package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.platform.PlatformAdapter.*; import net.skyblocknet.common.profile.*; import java.util.*; import java.util.function.*;
/** Builds real clickable menus (platform-independent). Every button either acts or says plainly it is not implemented. */
public final class Menus {
    private final ProfileManager pm; private final EconomyService eco; private final Bazaar bz; private final PlatformAdapter plat;
    public Menus(ProfileManager pm, EconomyService eco, Bazaar bz, PlatformAdapter plat) { this.pm = pm; this.eco = eco; this.bz = bz; this.plat = plat; }
    private static Slot s(String icon, String name, List<String> lore, Consumer<UUID> c) { return new Slot(icon, name, lore, c); }
    private Consumer<UUID> go(Function<PlayerProfile, MenuView> f) { return u -> pm.get(u).ifPresent(p -> plat.openMenu(u, f.apply(p))); }
    private Slot close() { return s("barrier", "§cClose", List.of(), u -> plat.openMenu(u, null)); }
    private Slot back(Function<PlayerProfile, MenuView> f) { return s("arrow", "§aGo Back", List.of(), go(f)); }
    private Slot notYet(String n) { return s("gray_dye", "§7" + n, List.of("§cNot implemented yet"), u -> plat.message(u, "§c" + n + " is not implemented yet.")); }
    private java.util.function.Consumer<UUID> islandHome;
    public Menus withIslandHome(java.util.function.Consumer<UUID> h) { islandHome = h; return this; }
    public static String coins(long c) { return String.format("%,d", c); }

    public MenuView main(PlayerProfile p) {
        Map<Integer, Slot> m = new LinkedHashMap<>();
        m.put(10, s("player_head", "§aYour SkyBlock Profile", List.of("§7Coins: §6" + coins(p.wallet())), go(this::profile)));
        m.put(11, s("diamond_sword", "§aYour Skills", List.of("§7View skill levels"), go(this::skills)));
        m.put(12, s("painting", "§aCollections", List.of("§7View item collections"), go(pp -> collections(pp, 0))));
        m.put(13, s("emerald", "§aBazaar", List.of("§7Buy and sell items"), go(this::bazaarCategories)));
        m.put(14, s("gold_ingot", "§aBank", List.of("§7Wallet: §6" + coins(p.wallet()), "§7Bank: §6" + coins(p.bank())), go(this::bank)));
        m.put(15, s("writable_book", "§aQuests", List.of("§7Track quest progress"), go(this::quests)));
        m.put(16, s("compass", "§aWarp to Hub", List.of("§7Teleport to the SkyBlock Hub"), u -> { double[] sp = MapPlan.spawn(MapPlan.area("hub").orElseThrow()); plat.teleport(u, "world", sp[0], sp[1], sp[2]); plat.openMenu(u, null); }));
        m.put(17, islandHome == null ? notYet("Your Island") : s("grass_block", "§aYour Island", List.of("§7Go to (or create) your island"), u -> { islandHome.accept(u); plat.openMenu(u, null); }));
        String[] later = {"Storage","Ender Chest","Crafting","Pets","Accessories","Calendar","Events","Auction House","Minions","Settings"}; int slot = 19;
        for (String n : later) m.put(slot++, notYet(n)); m.put(49, close());
        return new MenuView("§8SkyBlock Menu", 6, m); }
    public MenuView gameSelector(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>();
        m.put(11, s("grass_block", "§b§lSkyBlock", List.of("§7Build an island, mine, farm, fight.", "§eClick to travel to the Hub"), u -> { HubMap.Area h = HubMap.area("hub").orElseThrow();
            plat.message(u, "§aWarping to the SkyBlock Hub..."); double[] sp = MapPlan.spawn(MapPlan.area("hub").orElseThrow()); plat.teleport(u, "world", sp[0], sp[1], sp[2]); plat.openMenu(u, null); }));
        m.put(13, s("red_bed", "§e§lBedWars", List.of("§cNot implemented yet"), u -> plat.message(u, "§cBedWars is not implemented yet.")));
        m.put(15, s("iron_sword", "§c§lPvP", List.of("§cNot implemented yet"), u -> plat.message(u, "§cPvP is not implemented yet.")));
        m.put(22, s("bow", "§6§lDuels", List.of("§cNot implemented yet"), u -> plat.message(u, "§cDuels is not implemented yet.")));
        m.put(31, close()); return new MenuView("§8Game Menu", 4, m); }
    public MenuView profile(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>();
        m.put(13, s("player_head", "§a" + p.name(), List.of("§7Wallet: §6" + coins(p.wallet()), "§7Bank: §6" + coins(p.bank())), u -> {}));
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Profile", 6, m); }
    public MenuView skills(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); int i = 10;
        for (Skill sk : Skill.values()) { long xp = p.get(sk.key()); int lvl = SkillService.levelOf(sk, xp);
            m.put(i++, s("experience_bottle", "§a" + sk.name().charAt(0) + sk.name().substring(1).toLowerCase() + " " + lvl, List.of("§7XP: §b" + coins(xp), "§7Max level: " + sk.maxLevel()), u -> {})); }
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Your Skills", 6, m); }
    public MenuView collections(PlayerProfile p, int page) { Map<Integer, Slot> m = new LinkedHashMap<>(); int per = 28, pages = (Collections.IDS.size() + per - 1) / per; page = Math.max(0, Math.min(page, pages - 1)); int slot = 10;
        for (int k = page * per; k < Math.min(Collections.IDS.size(), (page + 1) * per); k++) { String id = Collections.IDS.get(k); if (slot % 9 == 8) slot += 2;
            m.put(slot++, s("paper", "§a" + id, List.of("§7Collected: §e" + coins(p.get("coll." + id)), "§7Tier: " + Collections.tier(p, id) + "/" + Collections.TIERS.length), u -> {})); }
        final int pg = page; if (page > 0) m.put(45, s("arrow", "§aPrevious Page", List.of(), go(pp -> collections(pp, pg - 1)))); if (page < pages - 1) m.put(53, s("arrow", "§aNext Page", List.of(), go(pp -> collections(pp, pg + 1))));
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Collections (" + (page + 1) + "/" + pages + ")", 6, m); }
    public MenuView quests(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); int i = 10;
        for (QuestService.Quest q : QuestService.ALL) m.put(i++, s(QuestService.done(p, q) ? "lime_dye" : "book", (QuestService.done(p, q) ? "§a✔ " : "§e") + q.name(), List.of("§7" + QuestService.progress(p, q) + "/" + q.amount(), "§7Reward: §6" + q.coins() + " coins"), u -> {}));
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Quests", 6, m); }
    public MenuView bank(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); Function<PlayerProfile, MenuView> self = this::bank;
        m.put(10, s("chest", "§aDeposit Everything", List.of("§7Wallet: §6" + coins(p.wallet())), act(self, x -> eco.deposit(x, x.wallet()), "Deposited")));
        m.put(11, s("chest", "§aDeposit Half", List.of(), act(self, x -> eco.deposit(x, x.wallet() / 2), "Deposited")));
        m.put(13, s("gold_block", "§6Bank Balance", List.of("§7Bank: §6" + coins(p.bank()), "§7Wallet: §6" + coins(p.wallet())), u -> {}));
        m.put(15, s("dispenser", "§aWithdraw Everything", List.of("§7Bank: §6" + coins(p.bank())), act(self, x -> eco.withdraw(x, x.bank()), "Withdrew")));
        m.put(16, s("dispenser", "§aWithdraw Half", List.of(), act(self, x -> eco.withdraw(x, x.bank() / 2), "Withdrew")));
        List<String> h = new ArrayList<>(); for (Transaction t : p.history()) { if (h.size() >= 8) break; h.add("§7" + t.kind() + " §6" + coins(t.amount()) + (t.note().isEmpty() ? "" : " §8" + t.note())); }
        m.put(31, s("book", "§aTransaction History", h.isEmpty() ? List.of("§7No transactions yet") : h, u -> {}));
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Bank", 6, m); }
    private Consumer<UUID> act(Function<PlayerProfile, MenuView> reopen, Function<PlayerProfile, EconomyService.Result> op, String verb) {
        return u -> pm.get(u).ifPresent(p -> { EconomyService.Result r = op.apply(p);
            plat.message(u, r == EconomyService.Result.OK ? "§a" + verb + " coins." : "§cNothing to do: " + r); plat.openMenu(u, reopen.apply(p)); }); }
    public MenuView bazaarCategories(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); int i = 10;
        for (String c : List.of("Farming", "Mining", "Combat", "Mob Drops", "Fishing", "Building", "Miscellaneous")) { long n = Collections.IDS.stream().filter(x -> Bazaar.category(x).equals(c)).count();
            m.put(i++, s("chest", "§a" + c, List.of("§7" + n + " products"), go(pp -> bazaarProducts(pp, c)))); }
        m.put(48, back(this::main)); m.put(49, close()); return new MenuView("§8Bazaar", 6, m); }
    public MenuView bazaarProducts(PlayerProfile p, String cat) { Map<Integer, Slot> m = new LinkedHashMap<>(); int i = 10;
        for (String id : Collections.IDS) if (Bazaar.category(id).equals(cat)) { if (i % 9 == 8) i += 2;
            OptionalLong sell = bz.bestSell(id), buy = bz.bestBuy(id);
            m.put(i++, s("paper", "§a" + id, List.of("§7Buy price: §6" + (sell.isPresent() ? coins(sell.getAsLong()) : "none"), "§7Sell price: §6" + (buy.isPresent() ? coins(buy.getAsLong()) : "none"),
                "§eLeft click: buy 1", "§eRight click: sell all you hold (" + p.get("item." + id) + ")"), u -> pm.get(u).ifPresent(pp -> {
                    Bazaar.Result r = bz.instantBuy(pp, id, 1); plat.message(u, r == Bazaar.Result.OK ? "§aBought 1x " + id : "§cCould not buy: " + r); plat.openMenu(u, bazaarProducts(pp, cat)); }))); }
        m.put(48, back(this::bazaarCategories)); m.put(49, close()); return new MenuView("§8Bazaar - " + cat, 6, m); }
}
