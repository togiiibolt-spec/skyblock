package net.skyblocknet.skyblock;
import net.skyblocknet.common.platform.PlatformAdapter; import java.util.*;
public final class NpcRegistry {
    public enum Type { BAZAAR("§6§lBAZAAR","§7Buy and sell items","bazaar"), AUCTION_HOUSE("§c§lAUCTION HOUSE","§7Buy and sell rare items","auction"), BANK("§a§lBANK","§7Store your coins","bank"),
        BLACKSMITH("§7§lBLACKSMITH","§7Reforge your gear","reforge"), WEAPONSMITH("§c§lWEAPONSMITH","§7Swords and bows","shop_weapons"), ARMORSMITH("§9§lARMORSMITH","§7Protect yourself","shop_armor"),
        ENCHANTER("§d§lENCHANTER","§7Enchant your items","enchant"), DUNGEON("§4§lDUNGEON","§7Descend into the Catacombs","dungeon"), PORTAL("§5§lPORTAL","§7Travel between areas","portals"), SKYBLOCK("§b§lSKYBLOCK","§7Play SkyBlock","game:skyblock"),
        BEDWARS("§e§lBEDWARS","§7Defend your bed","game:bedwars"), PVP("§c§lPVP","§7Fight in arenas","game:pvp"), DUELS("§6§lDUELS","§71v1 duels","game:duels"), PROFILE("§a§lPROFILE","§7View your stats","profile"),
        COLLECTION("§e§lCOLLECTIONS","§7Track progress","collections"), MINIONS("§b§lMINIONS","§7Manage minions","minions"), STORAGE("§8§lSTORAGE","§7Extra storage","storage"), SHOP("§a§lSHOP","§7Basic goods","shop"), QUEST("§e§lQUESTS","§7Get quests","quests");
        public final String title, subtitle, action; Type(String t, String s, String a) { title = t; subtitle = s; action = a; } }
    public record Spawn(Type type, String world, double x, double y, double z) {}
    private final List<Spawn> spawns = new ArrayList<>(); private final Map<UUID, Type> live = new LinkedHashMap<>();
    /** Config format, one NPC per line: TYPE|world|x|y|z   (# comments allowed). Unknown types are reported, not skipped silently. */
    public List<String> load(String config) { spawns.clear(); List<String> errors = new ArrayList<>(); int n = 0;
        for (String line : config.split("\n")) { n++; line = line.trim(); if (line.isEmpty() || line.startsWith("#")) continue; String[] f = line.split("\\|");
            try { spawns.add(new Spawn(Type.valueOf(f[0].trim().toUpperCase()), f[1].trim(), Double.parseDouble(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]))); }
            catch (Exception e) { errors.add("line " + n + ": " + line); } } return errors; }
    public List<Spawn> spawns() { return List.copyOf(spawns); }
    public synchronized int spawnAll(PlatformAdapter plat) { despawnAll(plat); for (Spawn s : spawns) live.put(plat.spawnNpc(s.world(), s.x(), s.y(), s.z(), s.type().title, List.of(s.type().title, s.type().subtitle)), s.type()); return live.size(); }
    public synchronized void despawnAll(PlatformAdapter plat) { for (UUID u : live.keySet()) plat.removeNpc(u); live.clear(); }
    public synchronized Optional<Type> typeOf(UUID npc) { return Optional.ofNullable(live.get(npc)); }
}
