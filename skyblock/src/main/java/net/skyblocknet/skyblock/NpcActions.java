package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.profile.*; import java.util.*;
/** What happens when a player right-clicks an NPC or uses the Game Menu item. Pure logic: the platform only forwards the click. */
public final class NpcActions {
    private final ProfileManager pm; private final Menus menus; private final PlatformAdapter plat;
    private MoreMenus more; private SmithMenus smith; private DungeonMenus dungeon;
    public NpcActions withSmith(SmithMenus m) { smith = m; return this; }
    public NpcActions withDungeon(DungeonMenus m) { dungeon = m; return this; }
    public NpcActions withMore(MoreMenus m) { more = m; return this; }
    public NpcActions(ProfileManager pm, Menus menus, PlatformAdapter plat) { this.pm = pm; this.menus = menus; this.plat = plat; }
    public void interact(UUID player, NpcRegistry.Type type) {
        Optional<PlayerProfile> o = pm.get(player); if (o.isEmpty()) return; PlayerProfile p = o.get(); String a = type.action;
        switch (a) {
            case "bank" -> plat.openMenu(player, menus.bank(p));
            case "bazaar" -> plat.openMenu(player, menus.bazaarCategories(p));
            case "profile" -> plat.openMenu(player, menus.profile(p));
            case "collections" -> plat.openMenu(player, menus.collections(p, 0));
            case "auction" -> { if (more != null) plat.openMenu(player, more.auctions(p, 0)); else plat.message(player, "§cAuction House is not available."); }
            case "minions" -> { if (more != null) plat.openMenu(player, more.minionList(p)); else plat.message(player, "§cMinions are not available."); }
            case "reforge" -> { if (smith != null) plat.openMenu(player, smith.gearList(p, "reforge")); else plat.message(player, "§cBlacksmith is not available."); }
            case "enchant" -> { if (smith != null) plat.openMenu(player, smith.gearList(p, "enchant")); else plat.message(player, "§cEnchanter is not available."); }
            case "shop_weapons" -> { if (smith != null) plat.openMenu(player, smith.shop(p, "sword", 0)); else plat.message(player, "§cShop is not available."); }
            case "shop_armor" -> { if (smith != null) plat.openMenu(player, smith.shop(p, "armor", 0)); else plat.message(player, "§cShop is not available."); }
            case "dungeon" -> { if (dungeon != null) plat.openMenu(player, dungeon.floors(p)); else plat.message(player, "§cDungeons are not available."); }
            case "quests" -> plat.openMenu(player, menus.quests(p));
            case "game:skyblock", "game:bedwars", "game:pvp", "game:duels" -> plat.openMenu(player, menus.gameSelector(p));
            default -> plat.message(player, "§c" + type.name() + " is not implemented yet.");
        }
    }
    /** Right-click with the Game Menu item. */
    public void gameMenuItem(UUID player) { pm.get(player).ifPresent(p -> plat.openMenu(player, menus.gameSelector(p))); }
    /** Right-click with the SkyBlock Menu item. */
    public void skyblockMenuItem(UUID player) { pm.get(player).ifPresent(p -> plat.openMenu(player, menus.main(p))); }
    /** Right-click another player: opens the player interaction menu. */
    public void playerClick(UUID viewer, UUID target) { if (more == null || viewer.equals(target)) return; pm.get(viewer).ifPresent(p -> plat.openMenu(viewer, more.playerMenu(p, target))); }
}
