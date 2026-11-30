package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class MiningService {
    public record Reward(String item, int base, long xp) {}
    public static final Map<String, Reward> REWARDS = Map.of("coal_ore", new Reward("coal", 1, 5), "iron_ore", new Reward("iron_ingot", 1, 7), "gold_ore", new Reward("gold_ingot", 1, 10), "lapis_ore", new Reward("lapis", 4, 8),
        "diamond_ore", new Reward("diamond", 1, 20), "nether_gold_ore", new Reward("gold_ingot", 2, 10), "obsidian", new Reward("obsidian", 1, 40));
    private final SkillService skills; private final QuestService quests; public MiningService(SkillService s, QuestService q) { skills = s; quests = q; }
    /** Mine an ore: pays items (scaled by mining fortune), mining XP, collections and quest progress. Empty if nothing was mined. */
    public Optional<Map<String, Long>> mine(PlayerProfile p, OreWorld w, int x, int y, int z, int fortune, long now, Random rng) {
        Optional<String> b = w.mine(x, y, z, now); if (b.isEmpty()) return Optional.empty(); Reward r = REWARDS.get(b.get()); if (r == null) return Optional.empty();
        double exp = r.base() * (1 + fortune / 100.0); long q = (long) exp; if (rng.nextDouble() < exp - q) q++;
        p.add("item." + r.item(), q); Collections.add(p, r.item(), q); skills.addXp(p, Skill.MINING, r.xp()); quests.event(p, "COLLECT", r.item(), q); return Optional.of(Map.of(r.item(), q)); }
}
