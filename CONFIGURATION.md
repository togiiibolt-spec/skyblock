# Configuration
All files live in `config/skyblocknet/` on the server (created on first start).
- `npcs.txt`: one NPC per line `TYPE|world|x|y|z`. Types: BAZAAR AUCTION_HOUSE BANK BLACKSMITH WEAPONSMITH ARMORSMITH ENCHANTER DUNGEON PORTAL SKYBLOCK BEDWARS PVP DUELS PROFILE COLLECTION MINIONS STORAGE SHOP QUEST. Reload: `/sbadmin reloadnpcs`.
- `profiles/<uuid>.profile`: per-player data (coins, bank, skills, collections, item stash, quest/PvP stats).
- `world-state.txt`: Bazaar orders, auctions, claim boxes, islands, minions. Saved every 5 min, on stop, and `/sbadmin save`.
Not configurable yet (hard-coded in Java): item stats, drop tables, prices, BedWars shop. Planned: move to config files.
