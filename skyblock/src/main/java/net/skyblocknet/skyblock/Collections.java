package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class Collections {
    public static final long[] TIERS = {50, 100, 250, 1000, 2500, 5000, 10000, 25000, 50000};
    public static final List<String> IDS = List.of("cobblestone","coal","iron_ingot","gold_ingot","diamond","emerald","redstone","lapis",
        "quartz","obsidian","gravel","sand","clay","ice","snow","wheat","carrot","potato","pumpkin","melon","sugar_cane","cactus","cocoa",
        "mushroom","nether_wart","wood","chicken","beef","pork","mutton","rabbit","rotten_flesh","bone","string","gunpowder","ender_pearl",
        "blaze_rod","magma_cream");
    public static int tierOf(long amount) { int t = 0; for (long x : TIERS) if (amount >= x) t++; return t; }
    /** Records a collected item; returns number of new tiers unlocked. */
    public static int add(PlayerProfile p, String id, long amt) {
        if (!IDS.contains(id) || amt <= 0) return 0;
        long now = p.add("coll." + id, amt); return tierOf(now) - tierOf(now - amt);
    }
    public static int tier(PlayerProfile p, String id) { return tierOf(p.get("coll." + id)); }
    /** Minion tier cap unlocked by a collection: tier 1 free, then +1 per collection tier (max 11 via 9 tiers + 2). */
    public static int maxMinionTier(PlayerProfile p, String id) { return Math.min(Minion.MAX_TIER, 2 + tier(p, id)); }
}
