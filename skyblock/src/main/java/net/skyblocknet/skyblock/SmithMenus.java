package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.*; import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.platform.PlatformAdapter.*; import net.skyblocknet.common.profile.*; import java.util.*; import java.util.function.*;
/** Weaponsmith/Armorsmith shops, Blacksmith (reforge) and Enchanter menus. */
public final class SmithMenus {
    private final ProfileManager pm; private final EconomyService eco; private final GearService gs; private final PlatformAdapter plat; private final Function<PlayerProfile, MenuView> mainMenu;
    public SmithMenus(ProfileManager pm, EconomyService eco, PlatformAdapter plat, Function<PlayerProfile, MenuView> mainMenu) { this.pm = pm; this.eco = eco; gs = new GearService(eco); this.plat = plat; this.mainMenu = mainMenu; }
    private static Slot s(String icon, String name, List<String> lore, Consumer<UUID> c) { return new Slot(icon, name, lore, c); }
    private Consumer<UUID> go(Function<PlayerProfile, MenuView> f) { return u -> pm.get(u).ifPresent(p -> plat.openMenu(u, f.apply(p))); }
    private Slot close() { return s("barrier", "§cClose", List.of(), u -> plat.openMenu(u, null)); }
    private Slot back(Function<PlayerProfile, MenuView> f) { return s("arrow", "§aGo Back", List.of(), go(f)); }
    private static String c(long n) { return String.format("%,d", n); }
    public static long price(ItemDefinition d) { return 100L * (long) Math.pow(4, d.rarity().ordinal()); }
    private static boolean sold(ItemDefinition d, String type) { return d.type().equals(type) && d.rarity().ordinal() <= Rarity.RARE.ordinal(); }

    public MenuView shop(PlayerProfile p, String type, int page) { Map<Integer, Slot> m = new LinkedHashMap<>(); List<ItemDefinition> l = ItemRegistry.all().stream().filter(d -> sold(d, type)).toList();
        int per = 28, pages = Math.max(1, (l.size() + per - 1) / per); page = Math.max(0, Math.min(page, pages - 1)); int slot = 10; final int pg = page;
        for (int k = page * per; k < Math.min(l.size(), (page + 1) * per); k++) { ItemDefinition d = l.get(k); if (slot % 9 == 8) slot += 2; List<String> lore = new ArrayList<>(d.lore()); lore.add(""); lore.add("§7Price: §6" + c(price(d)) + " coins"); lore.add("§eClick to buy");
            m.put(slot++, s(type.equals("sword") ? "iron_sword" : "iron_chestplate", d.displayName(), lore, u -> pm.get(u).ifPresent(pp -> { boolean ok = eco.charge(pp, price(d), "shop " + d.id()) == EconomyService.Result.OK;
                if (ok) GearBag.add(pp, new ItemInstance(d)); plat.message(u, ok ? "§aBought " + d.name() + "." : "§cNot enough coins."); plat.openMenu(u, shop(pp, type, pg)); }))); }
        if (page > 0) m.put(45, s("arrow", "§aPrevious Page", List.of(), go(pp -> shop(pp, type, pg - 1)))); if (page < pages - 1) m.put(53, s("arrow", "§aNext Page", List.of(), go(pp -> shop(pp, type, pg + 1))));
        m.put(48, back(mainMenu)); m.put(49, close()); return new MenuView(type.equals("sword") ? "§8Weaponsmith" : "§8Armorsmith", 6, m); }

    public MenuView gearList(PlayerProfile p, String mode) { Map<Integer, Slot> m = new LinkedHashMap<>(); int slot = 10;
        for (int idx : GearBag.indices(p)) { if (slot >= 44) break; if (slot % 9 == 8) slot += 2; ItemInstance it = GearBag.get(p, idx).get(); List<String> lore = new ArrayList<>(it.lore()); lore.add(""); lore.add("§eClick to " + (mode.equals("reforge") ? "reforge" : "enchant"));
            m.put(slot++, s(it.def.type().equals("sword") ? "iron_sword" : "iron_chestplate", it.displayName(), lore, go(pp -> mode.equals("reforge") ? reforgeMenu(pp, idx) : enchantMenu(pp, idx)))); }
        if (m.isEmpty()) m.put(22, s("barrier", "§7You own no gear", List.of("§7Buy some at the Weaponsmith or Armorsmith."), u -> {}));
        m.put(48, back(mainMenu)); m.put(49, close()); return new MenuView(mode.equals("reforge") ? "§8Blacksmith" : "§8Enchanter", 6, m); }

    public MenuView reforgeMenu(PlayerProfile p, int idx) { Optional<ItemInstance> o = GearBag.get(p, idx); if (o.isEmpty()) return gearList(p, "reforge"); ItemInstance it = o.get(); Map<Integer, Slot> m = new LinkedHashMap<>();
        m.put(4, s("anvil", it.displayName(), it.lore(), u -> {})); int slot = 10;
        for (Reforge r : Reforge.values()) { if (r == Reforge.NONE) continue; boolean ok = it.def.type().equals("sword") ? r.weapon : r.armor; if (!ok) continue; if (slot % 9 == 8) slot += 2;
            List<String> lore = new ArrayList<>(); double sc = 1 + it.def.rarity().ordinal() * 0.5; r.base.forEach((st, v) -> lore.add("§7" + st.label + ": §a+" + String.format("%.1f", v * sc))); lore.add(""); lore.add("§7Cost: §6" + c(GearService.reforgeCost(it)) + (it.reforge == r ? " §a(current)" : ""));
            m.put(slot++, s("grindstone", "§a" + r.name().charAt(0) + r.name().substring(1).toLowerCase(), lore, u -> pm.get(u).ifPresent(pp -> { ItemInstance cur = GearBag.get(pp, idx).orElse(null); if (cur == null) return;
                GearService.Result res = gs.reforge(pp, cur, r); if (res == GearService.Result.OK) GearBag.save(pp, idx, cur); plat.message(u, res == GearService.Result.OK ? "§aReforged!" : "§cCannot reforge: " + res); plat.openMenu(u, reforgeMenu(pp, idx)); }))); }
        m.put(48, back(pp -> gearList(pp, "reforge"))); m.put(49, close()); return new MenuView("§8Reforge", 6, m); }

    public MenuView enchantMenu(PlayerProfile p, int idx) { Optional<ItemInstance> o = GearBag.get(p, idx); if (o.isEmpty()) return gearList(p, "enchant"); ItemInstance it = o.get(); Map<Integer, Slot> m = new LinkedHashMap<>();
        m.put(4, s("enchanted_book", it.displayName(), it.lore(), u -> {})); int slot = 10;
        for (Enchant e : Enchant.values()) { if (!e.appliesTo(it.def.type())) continue; if (slot % 9 == 8) slot += 2; int cur = it.enchants.getOrDefault(e, 0), next = cur + 1;
            List<String> lore = new ArrayList<>(List.of("§7Level: §e" + cur + "/" + e.max)); lore.add(next > e.max ? "§aMax level" : "§7Next level cost: §6" + c(e.costPerLevel * next));
            m.put(slot++, s("book", "§9" + e.label, lore, u -> pm.get(u).ifPresent(pp -> { ItemInstance c2 = GearBag.get(pp, idx).orElse(null); if (c2 == null) return; int n = c2.enchants.getOrDefault(e, 0) + 1;
                GearService.Result res = gs.enchant(pp, c2, e, n); if (res == GearService.Result.OK) GearBag.save(pp, idx, c2); plat.message(u, res == GearService.Result.OK ? "§aEnchanted " + e.label + " " + n : "§cCannot enchant: " + res); plat.openMenu(u, enchantMenu(pp, idx)); }))); }
        m.put(48, back(pp -> gearList(pp, "enchant"))); m.put(49, close()); return new MenuView("§8Enchanting", 6, m); }
}
