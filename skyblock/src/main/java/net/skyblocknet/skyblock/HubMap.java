package net.skyblocknet.skyblock;
import java.util.*;
public final class HubMap {
    public record Area(String id, String name, int x, int y, int z) {}
    public record Portal(String from, String to, int x, int y, int z) {}
    public static final List<Area> AREAS; public static final List<Portal> PORTALS;
    static {
        String[] n = {"Hub","Village","Bazaar","Auction House","Bank","Blacksmith","Weaponsmith","Armorsmith","Wilderness","Graveyard","Coal Mine","Gold Mine","Deep Caverns","Gunpowder Mines","Lapis Quarry","Pigman's Den","Diamond Reserve","Obsidian Sanctuary","The End","Dungeon Hub"};
        List<Area> a = new ArrayList<>(); for (int i = 0; i < n.length; i++) a.add(new Area(n[i].toLowerCase().replace(" ", "_").replace("'", ""), n[i], (i % 5) * 400, 70, (i / 5) * 400)); AREAS = List.copyOf(a);
        // hub gateways + the progression chain from the spec
        String[][] p = {{"hub","village"},{"hub","bazaar"},{"hub","auction_house"},{"hub","bank"},{"hub","blacksmith"},{"hub","weaponsmith"},{"hub","armorsmith"},{"hub","wilderness"},{"hub","graveyard"},{"hub","coal_mine"},{"hub","dungeon_hub"},
            {"coal_mine","gold_mine"},{"gold_mine","deep_caverns"},{"deep_caverns","gunpowder_mines"},{"deep_caverns","lapis_quarry"},{"deep_caverns","pigmans_den"},{"deep_caverns","diamond_reserve"},{"diamond_reserve","obsidian_sanctuary"},{"hub","the_end"}};
        List<Portal> l = new ArrayList<>(); int k = 0; for (String[] x : p) { l.add(new Portal(x[0], x[1], (k % 10) * 6, 70, 50 + (k / 10) * 6)); k++; } PORTALS = List.copyOf(l);
    }
    public static Optional<Area> area(String id) { return AREAS.stream().filter(a -> a.id().equals(id)).findFirst(); }
    public static List<Portal> portalsFrom(String id) { return PORTALS.stream().filter(p -> p.from().equals(id)).toList(); }
    /** All areas reachable from the hub by walking portals. */
    public static Set<String> reachable(String from) { Set<String> seen = new LinkedHashSet<>(); Deque<String> q = new ArrayDeque<>(List.of(from));
        while (!q.isEmpty()) { String c = q.poll(); if (seen.add(c)) for (Portal p : portalsFrom(c)) q.add(p.to()); } return seen; }
}
