package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import net.skyblocknet.common.platform.PlatformAdapter.*; import net.skyblocknet.common.profile.*; import java.util.*; import java.util.function.*;
public final class DungeonMenus {
    private final ProfileManager pm; private final DungeonManager dm; private final PartyService parties; private final PlatformAdapter plat; private final Function<PlayerProfile, MenuView> back;
    public DungeonMenus(ProfileManager pm, DungeonManager dm, PartyService ps, PlatformAdapter plat, Function<PlayerProfile, MenuView> back) { this.pm = pm; this.dm = dm; parties = ps; this.plat = plat; this.back = back; }
    private static Slot s(String icon, String name, List<String> lore, Consumer<UUID> c) { return new Slot(icon, name, lore, c); }
    private Map<UUID, PlayerProfile> online(Collection<UUID> ids) { Map<UUID, PlayerProfile> m = new HashMap<>(); for (UUID u : ids) pm.get(u).ifPresent(p -> m.put(u, p)); return m; }
    public MenuView floors(PlayerProfile p) { Map<Integer, Slot> m = new LinkedHashMap<>(); String[] names = {"Entrance", "Floor 2", "Floor 3", "Floor 4", "Floor 5", "Floor 6", "Floor 7"};
        var party = parties.of(p.uuid); List<String> pl = new ArrayList<>(); if (party.isPresent()) for (UUID u : party.get().members) pl.add("§7- " + pm.get(u).map(PlayerProfile::name).orElse("?") + (u.equals(party.get().leader) ? " §6(leader)" : "")); else pl.add("§7Solo (no party)");
        for (int f = 1; f <= 7; f++) { final int fl = f; boolean ok = DungeonManager.unlocked(p, f); List<String> lore = new ArrayList<>(List.of(ok ? "§eClick to start" : "§cClear floor " + (f - 1) + " first", "", "§7Party:")); lore.addAll(pl);
            m.put(9 + f, s(ok ? "wither_skeleton_skull" : "barrier", (ok ? "§c" : "§7") + "The Catacombs - " + names[f - 1], lore, u -> pm.get(u).ifPresent(pp -> { DungeonManager.Started[] out = new DungeonManager.Started[1];
                var members = parties.of(u).map(x -> (Collection<UUID>) x.members).orElse(List.of(u)); var r = dm.start(pp, fl, online(members), System.nanoTime(), out);
                if (r == DungeonManager.StartResult.OK) { double[] sp = out[0].layout().spawn(out[0].ox(), out[0].oy(), out[0].oz()); plat.placeBlocks(out[0].layout().plan(out[0].ox(), out[0].oy(), out[0].oz())); for (UUID mu : out[0].run().party) { plat.teleport(mu, "world", sp[0], sp[1], sp[2]); plat.message(mu, "§cThe Catacombs, floor " + fl + " begins!"); } plat.openMenu(u, null); }
                else plat.message(u, "§cCannot start: " + r); }))); }
        m.put(28, s("cake", "§aCreate Party", List.of("§7Invite players by right-clicking them"), u -> { parties.create(u); plat.message(u, "§aParty created."); pm.get(u).ifPresent(pp -> plat.openMenu(u, floors(pp))); }));
        m.put(29, s("lime_dye", "§aAccept Party Invite", List.of(parties.hasInvite(p.uuid) ? "§eYou have an invite" : "§7No invites"), u -> { boolean ok = parties.accept(u); plat.message(u, ok ? "§aJoined the party." : "§cNo invite to accept."); pm.get(u).ifPresent(pp -> plat.openMenu(u, floors(pp))); }));
        m.put(30, s("red_dye", "§cLeave Party", List.of(), u -> { parties.leave(u); plat.message(u, "§7You left the party."); pm.get(u).ifPresent(pp -> plat.openMenu(u, floors(pp))); }));
        m.put(48, s("arrow", "§aGo Back", List.of(), u -> pm.get(u).ifPresent(pp -> plat.openMenu(u, back.apply(pp))))); m.put(49, s("barrier", "§cClose", List.of(), u -> plat.openMenu(u, null))); return new MenuView("§8Dungeon", 6, m); }
}
