# SkyBlockNetwork
Original SkyBlock-style network as a server-side Fabric mod (Minecraft 26.1.x). No proprietary assets.
Players use NPCs, menus, portals and items; commands are admin-only.

## Honest status
| Area | State |
|---|---|
| Core: profiles (file/JDBC), economy+bank, items/stats, `PlatformAdapter` | Done, tested |
| SkyBlock logic: skills, collections, 38 minions, 100 swords + 100 armor sets, 17 enchants, 10 reforges, mobs/drops/magic find, Bazaar, Auction House, islands (+ build rights), trading, quests, parties, dungeon runs, ore mining + respawn | Done as pure logic, tested |
| Menus: main, bank, bazaar, auction house, minions, skills, collections, quests, game selector, player right-click, trade, weapon/armor shops, blacksmith (reforge), enchanter, dungeon floors/party | Done, tested by simulated clicks |
| World generation (as block plans): lobby + 20 themed areas, walk-through portal gates, ore fields, island template, generated dungeon layouts (7 floors), 7 PvP arenas, BedWars map | Done, tested (geometry, connectivity, spawns) |
| Persistence: profiles (incl. owned gear) + `world-state.txt`, atomic writes | Done, round-trip tested |
| Games logic: queues, BedWars rules, PvP, Duels (Elo), instance routing, queue match -> game -> island spawns | Done, tested |
| Fabric module: chest GUIs, NPC + hologram spawn, portals, map build, ore break/respawn, protection, menus wired | Written, **NOT compiled/verified against 26.1** |
| NOT built: Fabric hooks that run BedWars/PvP/Duels/dungeon matches in-world (player damage, kills, bed breaking, mob spawning, boss fights, timers), buildings/structures, pets, accessories, calendar/events, crafting/storage menus, Velocity proxy plugin, config-file externalisation | Not built |

Test count: see `gradle runChecks` (7 suites).

## Build with GitHub Actions
Push this folder to a repo. Actions runs `.github/workflows/build.yml`:
- **checks** job: runs all logic tests.
- **fabric** job: builds the mod; download the `skyblocknet-mod` artifact. If it fails, download `fabric-build-log` and send me the errors.
See BUILD.md for local builds and the list of lines most likely to need fixes.
