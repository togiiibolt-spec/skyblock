package net.skyblocknet.skyblock;
import net.skyblocknet.common.world.BlockPlan; import java.util.*;
/** The SkyBlock world: lobby + 20 themed areas (circular platforms) with walk-through portal gates, NPC positions and hologram labels. */
public final class MapPlan {
    public record Area(String id, String name, int x, int y, int z, String floor) {}
    /** A portal gate. Interior is a 3x3 footprint, 4 tall, centred on (cx,cz) starting at y. Stepping inside triggers the teleport. */
    public record Gate(String from, String to, String label, int cx, int y, int cz, boolean alongZ) {
        public boolean contains(double px, double py, double pz) { return px >= cx - 1 && px < cx + 2 && pz >= cz - 1 && pz < cz + 2 && py >= y && py < y + 5; } }
    public record Holo(double x, double y, double z, List<String> lines) {}
    public static final int RADIUS = 40, GATE_RING = 28;
    private static final Map<String, String> FLOOR = Map.ofEntries(Map.entry("hub", "stone_bricks"), Map.entry("village", "grass_block"), Map.entry("bazaar", "smooth_sandstone"), Map.entry("auction_house", "quartz_block"),
        Map.entry("bank", "polished_andesite"), Map.entry("blacksmith", "cobblestone"), Map.entry("weaponsmith", "deepslate_bricks"), Map.entry("armorsmith", "stone_bricks"), Map.entry("wilderness", "podzol"),
        Map.entry("graveyard", "coarse_dirt"), Map.entry("coal_mine", "stone"), Map.entry("gold_mine", "stone"), Map.entry("deep_caverns", "deepslate"), Map.entry("gunpowder_mines", "gravel"),
        Map.entry("lapis_quarry", "stone"), Map.entry("pigmans_den", "netherrack"), Map.entry("diamond_reserve", "deepslate"), Map.entry("obsidian_sanctuary", "obsidian"), Map.entry("the_end", "end_stone"), Map.entry("dungeon_hub", "blackstone"));
    private static final Map<String, String> ORE = Map.of("coal_mine", "coal_ore", "gold_mine", "gold_ore", "deep_caverns", "iron_ore", "lapis_quarry", "lapis_ore", "diamond_reserve", "diamond_ore", "pigmans_den", "nether_gold_ore", "obsidian_sanctuary", "obsidian");
    private static final List<Area> AREAS; private static final Map<String, String> PARENT = new HashMap<>();
    static {
        List<Area> l = new ArrayList<>(); l.add(new Area("lobby", "Lobby", -1000, 70, 0, "smooth_quartz"));
        for (HubMap.Area a : HubMap.AREAS) l.add(new Area(a.id(), a.name(), a.x(), a.y(), a.z(), FLOOR.getOrDefault(a.id(), "stone")));
        AREAS = List.copyOf(l); Deque<String> q = new ArrayDeque<>(List.of("hub")); Set<String> seen = new HashSet<>(Set.of("hub"));
        while (!q.isEmpty()) { String c = q.poll(); for (HubMap.Portal p : HubMap.portalsFrom(c)) if (seen.add(p.to())) { PARENT.put(p.to(), c); q.add(p.to()); } }
    }
    public static boolean isOreBlock(String id) { return id.endsWith("_ore") || id.equals("obsidian"); }
    public static boolean hasOre(String areaId) { return ORE.containsKey(areaId); }
    public static List<Area> areas() { return AREAS; }
    public static Optional<Area> area(String id) { return AREAS.stream().filter(a -> a.id().equals(id)).findFirst(); }
    public static Optional<String> parent(String id) { return Optional.ofNullable(PARENT.get(id)); }
    /** Where a player appears: centre of the area, standing on the floor (floor top is y-1). */
    public static double[] spawn(Area a) { return new double[]{a.x() + 0.5, a.y(), a.z() + 0.5}; }

    static List<String[]> gateDefs(Area a) { List<String[]> d = new ArrayList<>();
        if (a.id().equals("lobby")) { d.add(new String[]{"hub", "SkyBlock Hub"}); return d; }
        for (HubMap.Portal p : HubMap.portalsFrom(a.id())) d.add(new String[]{p.to(), area(p.to()).orElseThrow().name()});
        if (a.id().equals("hub")) { d.add(new String[]{"island", "Your Island"}); d.add(new String[]{"lobby", "Lobby"}); }
        else { String par = PARENT.get(a.id()); if (par != null) { d.add(new String[]{par, "Back: " + area(par).orElseThrow().name()}); if (!par.equals("hub")) d.add(new String[]{"hub", "Hub"}); } }
        return d; }
    public static List<Gate> gates(Area a) { List<String[]> defs = gateDefs(a); List<Gate> g = new ArrayList<>(); int n = defs.size();
        for (int i = 0; i < n; i++) { double ang = 2 * Math.PI * i / n; double cos = Math.cos(ang), sin = Math.sin(ang);
            g.add(new Gate(a.id(), defs.get(i)[0], defs.get(i)[1], a.x() + (int) Math.round(GATE_RING * cos), a.y(), a.z() + (int) Math.round(GATE_RING * sin), Math.abs(cos) >= Math.abs(sin))); } return g; }
    public static List<Holo> holograms(Area a) { List<Holo> h = new ArrayList<>(); h.add(new Holo(a.x() + 0.5, a.y() + 6, a.z() + 0.5, List.of("§6§l" + a.name().toUpperCase(), "§7SkyBlock")));
        for (Gate g : gates(a)) h.add(new Holo(g.cx() + 0.5, g.y() + 6, g.cz() + 0.5, List.of("§b§l" + g.label(), "§7Walk through to travel"))); return h; }

    public static BlockPlan build(Area a) {
        BlockPlan p = new BlockPlan(); int y = a.y(), R = RADIUS;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) if (dx * dx + dz * dz <= R * R) { int x = a.x() + dx, z = a.z() + dz; p.set(x, y - 1, z, a.floor()); p.set(x, y - 2, z, "stone_bricks"); p.set(x, y - 3, z, "stone"); }
        p.fillBox(a.x() - 2, y - 1, a.z() - 2, a.x() + 2, y - 1, a.z() + 2, "polished_andesite"); p.set(a.x(), y - 1, a.z(), "sea_lantern");
        for (int sx : new int[]{-12, 12}) for (int sz : new int[]{-12, 12}) { p.fillBox(a.x() + sx, y, a.z() + sz, a.x() + sx, y + 2, a.z() + sz, "stone_bricks"); p.set(a.x() + sx, y + 3, a.z() + sz, "sea_lantern"); }
        String ore = ORE.get(a.id()); if (ore != null) { Random r = new Random(a.id().hashCode());
            for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) { int d2 = dx * dx + dz * dz; if (d2 < 100 || d2 > 400 || r.nextDouble() > 0.06) continue; if (!p.has(a.x() + dx, y, a.z() + dz)) p.set(a.x() + dx, y, a.z() + dz, ore); } }
        for (Gate g : gates(a)) { for (int h = 0; h <= 4; h++) for (int w = -2; w <= 2; w++) { if (!(Math.abs(w) == 2 || h == 4)) continue;
                int x = g.cx() + (g.alongZ() ? 0 : w), z = g.cz() + (g.alongZ() ? w : 0); p.set(x, y + h, z, (h == 4 && Math.abs(w) == 2) ? "sea_lantern" : "polished_blackstone"); } }
        return p; }

    /** NPCs per area, spread on a ring of radius 8 around the centre. */
    private static final Map<String, List<NpcRegistry.Type>> NPCS = Map.ofEntries(
        Map.entry("lobby", List.of(NpcRegistry.Type.SKYBLOCK, NpcRegistry.Type.BEDWARS, NpcRegistry.Type.PVP, NpcRegistry.Type.DUELS, NpcRegistry.Type.PROFILE)),
        Map.entry("hub", List.of(NpcRegistry.Type.PORTAL, NpcRegistry.Type.QUEST, NpcRegistry.Type.COLLECTION, NpcRegistry.Type.MINIONS, NpcRegistry.Type.STORAGE, NpcRegistry.Type.SHOP, NpcRegistry.Type.PROFILE, NpcRegistry.Type.ENCHANTER)),
        Map.entry("village", List.of(NpcRegistry.Type.QUEST, NpcRegistry.Type.SHOP)), Map.entry("bazaar", List.of(NpcRegistry.Type.BAZAAR)), Map.entry("auction_house", List.of(NpcRegistry.Type.AUCTION_HOUSE)),
        Map.entry("bank", List.of(NpcRegistry.Type.BANK)), Map.entry("blacksmith", List.of(NpcRegistry.Type.BLACKSMITH)), Map.entry("weaponsmith", List.of(NpcRegistry.Type.WEAPONSMITH)),
        Map.entry("armorsmith", List.of(NpcRegistry.Type.ARMORSMITH)), Map.entry("dungeon_hub", List.of(NpcRegistry.Type.DUNGEON)), Map.entry("graveyard", List.of(NpcRegistry.Type.QUEST)));
    public static List<NpcRegistry.Spawn> npcSpawns() { List<NpcRegistry.Spawn> out = new ArrayList<>();
        for (Area a : AREAS) { List<NpcRegistry.Type> t = NPCS.getOrDefault(a.id(), List.of()); for (int i = 0; i < t.size(); i++) { double ang = 2 * Math.PI * i / t.size();
            out.add(new NpcRegistry.Spawn(t.get(i), "world", a.x() + 0.5 + Math.round(8 * Math.cos(ang)), a.y(), a.z() + 0.5 + Math.round(8 * Math.sin(ang)))); } } return out; }
    public static String defaultNpcConfig() { StringBuilder sb = new StringBuilder("# TYPE|world|x|y|z (generated from MapPlan; edit freely)\n");
        for (NpcRegistry.Spawn s : npcSpawns()) sb.append(s.type().name()).append('|').append(s.world()).append('|').append(s.x()).append('|').append(s.y()).append('|').append(s.z()).append('\n'); return sb.toString(); }
}
