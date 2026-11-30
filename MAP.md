# SkyBlock map
Everything is generated from code (`MapPlan`), so it is the same on every server and changes with a rebuild.
- **World:** one overworld. Lobby at (-1000, 70, 0). Hub at (0, 70, 0). Other 19 areas on a 400-block grid (x 0..1600, z 0..1200). Islands on a 1000-block grid starting at z=10000.
- **Each area:** 40-block-radius themed platform, spawn pad, 4 lantern pillars, a ring of portal gates 28 blocks from the centre, floating labels. Mining areas (Coal, Gold, Deep Caverns, Lapis, Pigman's Den, Diamond Reserve, Obsidian Sanctuary) have ore blocks scattered around the middle.
- **Portals:** a black frame with lantern corners; walk through the 3x3 opening (4 high). 3-second cooldown stops ping-pong. Routes: Lobby <-> Hub; Hub -> every area, Your Island and Lobby; Coal -> Gold -> Deep Caverns -> (Gunpowder / Lapis / Pigman's Den / Diamond Reserve) -> Obsidian Sanctuary; every area has Back (and Hub) gates.
- **Islands:** the first walk through "Your Island" (or the SkyBlock Menu button) creates a 7x7 island with a tree and chest.
- **First start** builds the whole map (about 400k blocks, a minute or so) and writes `config/skyblocknet/map-built.flag`. `/sbadmin rebuildmap` rebuilds.
- **Ores:** mining gives items + Mining XP (scaled by fortune), the block turns to bedrock and returns after 30s.
- **Protection:** lobby/hub/arenas/dungeons cannot be broken (admins excepted); islands only by owner/members inside their border.
- **Arenas:** 7 PvP arenas at x=-3000..-1800 (z=0); BedWars map at (-5000,70,0) with 8 team islands, 4 diamond + 1 emerald generators; dungeons generated per run at x=-8000.
- **Not done:** buildings/structures (platforms and gates only), block-placement protection (only breaking is checked), BedWars/PvP/dungeon match logic is not hooked to in-world events yet. Beds are two adjacent bed blocks; their facing/part may need tweaking in-game.
