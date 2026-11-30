package net.skyblocknet.fabric;
import net.fabricmc.api.ModInitializer; import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.*; import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.*; import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands; import net.minecraft.network.chat.Component; import net.minecraft.server.MinecraftServer; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.InteractionResult; import net.minecraft.world.item.*;
import net.skyblocknet.common.profile.*; import net.skyblocknet.skyblock.*;
import net.skyblocknet.common.world.BlockPlan;
import java.nio.file.*; import java.util.*;

public final class SkyBlockMod implements ModInitializer {
    private static final List<Object[]> tasks = new ArrayList<>(); private static int tick;
    static void schedule(Runnable r, int every) { tasks.add(new Object[]{r, every}); }
    private ProfileManager pm; private EconomyService eco; private NpcActions actions; private final NpcRegistry npcs = new NpcRegistry(); private FabricPlatform plat; private Path dir; private WorldState world; private MinecraftServer server;
    private final PartyService parties = new PartyService(); private TradeHub trades; private final IslandService islands = new IslandService(); private final MinionStore minions = new MinionStore(); private final PortalService portals = new PortalService();
    private OreWorld ores; private MiningService mining; private final Random rng = new Random(); private IslandActions islandActions; private final List<UUID> holograms = new ArrayList<>(); private static final double[] LOBBY = MapPlan.spawn(MapPlan.area("lobby").orElseThrow());

    @Override public void onInitialize() {
        dir = FabricLoader.getInstance().getConfigDir().resolve("skyblocknet");
        try { Files.createDirectories(dir); pm = new ProfileManager(new FileProfileRepository(dir.resolve("profiles"))); } catch (Exception e) { throw new RuntimeException(e); }
        eco = new EconomyService(pm); trades = new TradeHub(pm, eco);
        Claims bzClaims = new Claims(), ahClaims = new Claims(); Bazaar bz = new Bazaar(eco, bzClaims); AuctionHouse ah = new AuctionHouse(eco, ahClaims, System::currentTimeMillis);
        world = new WorldState(bz, bzClaims, ah, ahClaims, islands, minions);
        try { world.load(dir.resolve("world-state.txt")); } catch (Exception e) { System.err.println("[SkyBlockNetwork] could not load world-state.txt: " + e); }

        ServerLifecycleEvents.SERVER_STARTED.register(srv -> {
            server = srv; plat = new FabricPlatform(srv); plat.builder = new WorldBuilder(srv.overworld()); islandActions = new IslandActions(islands, plat);
            Menus menus = new Menus(pm, eco, bz, plat).withIslandHome(islandActions::home);
            MoreMenus more = new MoreMenus(pm, eco, ah, minions, islands, parties, trades, plat, menus::main, System::currentTimeMillis);
            SkillService skills = new SkillService(eco); QuestService quests = new QuestService(eco, skills);
            SmithMenus smith = new SmithMenus(pm, eco, plat, menus::main); DungeonMenus dmenus = new DungeonMenus(pm, new DungeonManager(parties, quests), parties, plat, menus::main);
            actions = new NpcActions(pm, menus, plat).withMore(more).withSmith(smith).withDungeon(dmenus);
            ores = OreWorld.build(); mining = new MiningService(skills, quests); schedule(this::respawnOres, 20);
            schedule(() -> { if (plat.builder.busy()) plat.builder.step(3000); }, 1);          // place map blocks over time
            schedule(this::checkPortals, 4); schedule(this::saveAll, 6000);
            Path flag = dir.resolve("map-built.flag");
            if (!Files.exists(flag)) { System.out.println("[SkyBlockNetwork] building the SkyBlock map (first start, takes a minute)...");
                for (MapPlan.Area a : MapPlan.areas()) plat.builder.addLazy(() -> MapPlan.build(a));
                plat.builder.whenIdle(() -> { try { Files.writeString(flag, "built"); } catch (Exception e) { } System.out.println("[SkyBlockNetwork] map built."); spawnWorldEntities(); }); }
            else spawnWorldEntities(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(srv -> { removeWorldEntities(); saveAll(); });
        ServerTickEvents.END_SERVER_TICK.register(srv -> { tick++; for (Object[] t : tasks) if (tick % (int) t[1] == 0) ((Runnable) t[0]).run(); });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, srv) -> { ServerPlayer p = handler.getPlayer(); pm.load(p.getUUID(), p.getName().getString()); giveMenuItems(p); p.teleportTo(LOBBY[0], LOBBY[1], LOBBY[2]); });  // everyone starts in the lobby
        ServerPlayConnectionEvents.DISCONNECT.register((handler, srv) -> { var id = handler.getPlayer().getUUID(); trades.end(id); parties.leave(id); portals.forget(id); pm.unload(id); });

        // Ore mining + map protection. Ores give items/XP and turn to bedrock, then respawn. Everything else on the map is protected; islands only for their owner/members.
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> allowBreak(player, pos.getX(), pos.getY(), pos.getZ()));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() || actions == null) return InteractionResult.PASS;
            if (entity instanceof ServerPlayer target) { actions.playerClick(player.getUUID(), target.getUUID()); return InteractionResult.SUCCESS; }
            var type = npcs.typeOf(entity.getUUID()); if (type.isEmpty()) return InteractionResult.PASS;
            actions.interact(player.getUUID(), type.get()); return InteractionResult.SUCCESS; });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || actions == null) return InteractionResult.PASS;
            var st = player.getItemInHand(hand);
            if (st.is(Items.COMPASS)) { actions.gameMenuItem(player.getUUID()); return InteractionResult.SUCCESS; }
            if (st.is(Items.NETHER_STAR)) { actions.skyblockMenuItem(player.getUUID()); return InteractionResult.SUCCESS; }
            return InteractionResult.PASS; });

        CommandRegistrationCallback.EVENT.register((dispatcher, ctx, env) -> dispatcher.register(Commands.literal("sbadmin")
            .requires(src -> src.hasPermission(2))     // [VERIFY] permission API in 26.1
            .then(Commands.literal("save").executes(c -> { saveAll(); c.getSource().sendSuccess(() -> Component.literal("Saved."), false); return 1; }))
            .then(Commands.literal("reloadnpcs").executes(c -> { removeWorldEntities(); spawnWorldEntities(); c.getSource().sendSuccess(() -> Component.literal("Respawned NPCs and labels."), false); return 1; }))
            .then(Commands.literal("rebuildmap").executes(c -> { try { Files.deleteIfExists(dir.resolve("map-built.flag")); } catch (Exception e) { } removeWorldEntities();
                for (MapPlan.Area a : MapPlan.areas()) plat.builder.addLazy(() -> MapPlan.build(a)); plat.builder.whenIdle(this::spawnWorldEntities);
                c.getSource().sendSuccess(() -> Component.literal("Rebuilding map in the background."), false); return 1; }))));
    }
    private boolean allowBreak(net.minecraft.world.entity.player.Player player, int x, int y, int z) {
        if (!(player instanceof ServerPlayer sp) || ores == null || plat == null) return true; UUID id = sp.getUUID(); boolean admin = plat.hasPermission(id, "skyblocknet.admin");
        if (ores.isOre(x, y, z)) { var prof = pm.get(id);
            if (prof.isPresent() && ores.isMineable(x, y, z)) { int fortune = (int) SkillService.bonus(prof.get(), Skill.MINING);
                mining.mine(prof.get(), ores, x, y, z, fortune, System.currentTimeMillis(), rng).ifPresent(m -> { m.forEach((k, v) -> plat.message(id, "§a+" + v + " " + k)); plat.placeBlocks(new BlockPlan().set(x, y, z, OreWorld.PLACEHOLDER)); }); }
            return false; }                                                   // vanilla break is always cancelled for ores (we replace the block ourselves)
        if (z >= 10_000) return admin || islands.canBuild(id, x, z);          // island world: owner/members only
        return admin; }                                                       // lobby, hub, arenas, dungeons: protected
    private void respawnOres() { var due = ores.due(System.currentTimeMillis()); if (due.isEmpty()) return; BlockPlan p = new BlockPlan(); for (var o : due) p.set(o.x(), o.y(), o.z(), o.block()); plat.placeBlocks(p); }
    /** Walk-through portals: runs every 4 ticks, so cost is (players x ~35 gates) cheap box checks. */
    private void checkPortals() {
        if (server == null) return; long now = System.currentTimeMillis();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) portals.check(p.getUUID(), p.getX(), p.getY(), p.getZ(), now).ifPresent(d -> {
            if (d.areaId().equals("island")) islandActions.home(p.getUUID()); else { p.teleportTo(d.x(), d.y(), d.z()); p.sendSystemMessage(Component.literal("§bTraveling to " + MapPlan.area(d.areaId()).map(MapPlan.Area::name).orElse(d.areaId()) + "...")); } });
    }
    private void spawnWorldEntities() {
        Path f = dir.resolve("npcs.txt");
        try { if (!Files.exists(f)) Files.writeString(f, MapPlan.defaultNpcConfig()); for (String e : npcs.load(Files.readString(f))) System.err.println("[SkyBlockNetwork] bad npcs.txt " + e); } catch (Exception e) { throw new RuntimeException(e); }
        int n = npcs.spawnAll(plat);
        for (MapPlan.Area a : MapPlan.areas()) for (MapPlan.Holo h : MapPlan.holograms(a)) { UUID u = plat.spawnHologram("world", h.x(), h.y(), h.z(), h.lines()); if (u != null) holograms.add(u); }
        System.out.println("[SkyBlockNetwork] spawned " + n + " NPCs and " + holograms.size() + " labels");
    }
    private void removeWorldEntities() { if (plat == null) return; npcs.despawnAll(plat); for (UUID u : holograms) plat.removeNpc(u); holograms.clear(); }
    private void saveAll() { pm.flushDirty(); try { world.save(dir.resolve("world-state.txt")); } catch (Exception e) { System.err.println("[SkyBlockNetwork] world save failed: " + e); } }
    private void giveMenuItems(ServerPlayer p) {
        if (!hasItem(p, Items.COMPASS)) p.getInventory().add(FabricPlatform.stack("compass", "§a§lGame Menu §7(Right Click)", List.of("§7Pick a game to play.")));
        if (!hasItem(p, Items.NETHER_STAR)) p.getInventory().add(FabricPlatform.stack("nether_star", "§a§lSkyBlock Menu §7(Right Click)", List.of("§7Profile, skills, bank, bazaar...")));
    }
    private boolean hasItem(ServerPlayer p, Item it) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(it)) return true; return false; }
}
