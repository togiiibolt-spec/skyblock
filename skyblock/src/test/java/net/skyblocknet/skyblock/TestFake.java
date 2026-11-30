package net.skyblocknet.skyblock;
import net.skyblocknet.common.items.ItemDefinition; import net.skyblocknet.common.platform.PlatformAdapter; import java.util.*;
class TestFake implements PlatformAdapter { MenuView last; List<String> msgs = new ArrayList<>(); List<String> tps = new ArrayList<>(); int placed; Map<UUID, MenuView> perPlayer = new HashMap<>();
    public String minecraftVersion() { return "fake"; } public void openMenu(UUID p, MenuView m) { last = m; perPlayer.put(p, m); } public void giveItem(UUID p, ItemDefinition i, int c) {}
    public void teleport(UUID p, String w, double x, double y, double z) { tps.add(w + "@" + (int) x + "," + (int) z); } public void message(UUID p, String t) { msgs.add(t); }
    public UUID spawnNpc(String w, double x, double y, double z, String n, List<String> h) { return UUID.randomUUID(); } public void removeNpc(UUID n) {} public void runRepeating(Runnable r, int t) {} public boolean hasPermission(UUID p, String n) { return false; }
    public void placeBlocks(net.skyblocknet.common.world.BlockPlan plan) { placed++; }
    void click(UUID who, int slot) { perPlayer.get(who).slots().get(slot).onClick().accept(who); } }
