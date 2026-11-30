package net.skyblocknet.fabric;
import net.minecraft.core.component.DataComponents; import net.minecraft.network.chat.Component; import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.SimpleContainer; import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.*; import net.minecraft.world.item.component.ItemLore; import net.minecraft.core.registries.BuiltInRegistries; import net.minecraft.resources.Identifier;
import net.skyblocknet.common.items.ItemDefinition; import net.skyblocknet.common.platform.PlatformAdapter;
import java.util.*;

/** Implements PlatformAdapter for Fabric 26.1. This is the only class (with MenuGui/SkyBlockMod) that touches net.minecraft.*. */
public final class FabricPlatform implements PlatformAdapter {
    private final MinecraftServer server; private final Map<UUID, UUID> npcEntities = new HashMap<>();
    WorldBuilder builder;
    FabricPlatform(MinecraftServer s) { server = s; }
    @Override public void placeBlocks(net.skyblocknet.common.world.BlockPlan plan) { if (builder != null) builder.addPlan(plan); }
    /** One invisible armor stand per line, stacked downward. [VERIFY] EntityType.create + ArmorStand setters in 26.1. */
    @Override public UUID spawnHologram(String world, double x, double y, double z, List<String> lines) {
        var level = server.overworld(); UUID first = null;
        for (int i = 0; i < lines.size(); i++) { var st = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND); if (st == null) continue;
            st.setPos(x, y - i * 0.3, z); st.setInvisible(true); st.setNoGravity(true); st.setInvulnerable(true); st.setCustomName(Component.literal(lines.get(i))); st.setCustomNameVisible(true); level.addFreshEntity(st); if (first == null) first = st.getUUID(); }
        return first; }
    @Override public String minecraftVersion() { return server.getServerVersion(); }
    private ServerPlayer player(UUID u) { return server.getPlayerList().getPlayer(u); }

    /** [VERIFY] registry lookup name (getValue vs get) and Identifier factory in 26.1. Unknown icon -> paper. */
    static Item item(String icon) {
        try { Item i = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(icon)); return i == null ? Items.PAPER : i; } catch (Exception e) { return Items.PAPER; }
    }
    static ItemStack stack(String icon, String name, List<String> lore) {
        ItemStack st = new ItemStack(item(icon));
        st.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        List<Component> l = new ArrayList<>(); for (String s : lore) l.add(Component.literal(s)); st.set(DataComponents.LORE, new ItemLore(l));
        return st;
    }
    /** Menus must be opened on the server thread; click handlers may call this re-entrantly, so we defer one tick. */
    @Override public void openMenu(UUID u, MenuView view) {
        server.execute(() -> { ServerPlayer p = player(u); if (p == null) return;
            if (view == null) { p.closeContainer(); return; }
            SimpleContainer c = new SimpleContainer(54);
            for (var e : view.slots().entrySet()) if (e.getKey() >= 0 && e.getKey() < 54) c.setItem(e.getKey(), stack(e.getValue().icon(), e.getValue().name(), e.getValue().lore()));
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new MenuGui(id, inv, c, view), Component.literal(view.title()))); });
    }
    @Override public void giveItem(UUID u, ItemDefinition d, int count) {
        ServerPlayer p = player(u); if (p == null) return;
        ItemStack st = stack(d.type().equals("sword") ? "iron_sword" : "iron_chestplate", d.displayName(), d.lore()); st.setCount(Math.max(1, count));
        if (!p.getInventory().add(st)) p.drop(st, false);
    }
    @Override public void teleport(UUID u, String world, double x, double y, double z) { ServerPlayer p = player(u); if (p != null) p.teleportTo(x, y, z); } // [VERIFY] single-world for now; per-world teleport TODO
    @Override public void message(UUID u, String text) { ServerPlayer p = player(u); if (p != null) p.sendSystemMessage(Component.literal(text)); }
    @Override public UUID spawnNpc(String world, double x, double y, double z, String name, List<String> hologram) {
        // [VERIFY - least certain method] entity creation API. Uses an AI-less, invulnerable villager named by `name`.
        var level = server.overworld(); var v = net.minecraft.world.entity.EntityType.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        v.setPos(x, y, z); v.setCustomName(Component.literal(name)); v.setCustomNameVisible(true); v.setNoAi(true); v.setInvulnerable(true); v.setSilent(true); level.addFreshEntity(v);
        npcEntities.put(v.getUUID(), v.getUUID()); return v.getUUID();
    }
    @Override public void removeNpc(UUID npc) { var e = server.overworld().getEntity(npc); if (e != null) e.discard(); npcEntities.remove(npc); }
    @Override public void runRepeating(Runnable r, int ticks) { SkyBlockMod.schedule(r, ticks); }
    @Override public boolean hasPermission(UUID u, String node) { ServerPlayer p = player(u); return p != null && server.getPlayerList().isOp(p.nameAndId()); } // [VERIFY] 26.1 permission API
}
