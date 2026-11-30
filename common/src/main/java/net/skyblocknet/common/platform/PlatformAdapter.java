package net.skyblocknet.common.platform;
import net.skyblocknet.common.items.ItemDefinition; import java.util.*;
/**
 * The ONLY surface that must be reimplemented per Minecraft version.
 * Game logic in common/ never imports net.minecraft.*.
 */
public interface PlatformAdapter {
    String minecraftVersion();
    void openMenu(UUID player, MenuView menu);
    void giveItem(UUID player, ItemDefinition item, int count);
    void teleport(UUID player, String world, double x, double y, double z);
    void message(UUID player, String legacyColoredText);
    UUID spawnNpc(String world, double x, double y, double z, String name, List<String> hologram);
    void removeNpc(UUID npc);
    void runRepeating(Runnable r, int ticks);
    boolean hasPermission(UUID player, String node);
    /** Queue blocks to be placed in the world (platform spreads the work over ticks). Default: no-op. */
    default void placeBlocks(net.skyblocknet.common.world.BlockPlan plan) {}
    /** Floating text with no body. Default: unsupported (returns null). */
    default UUID spawnHologram(String world, double x, double y, double z, List<String> lines) { return null; }
    /** Abstract GUI: platform renders slots, calls back on click. */
    record MenuView(String title, int rows, Map<Integer, Slot> slots) {}
    record Slot(String icon, String name, List<String> lore, java.util.function.Consumer<UUID> onClick) {}
}
