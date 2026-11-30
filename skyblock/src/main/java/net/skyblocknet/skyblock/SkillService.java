package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*;
public final class SkillService {
    private final EconomyService eco;
    public SkillService(EconomyService e) { eco = e; }
    /** XP needed to go from level l-1 to l. */
    public static long need(int l) { return (long) (100 * Math.pow(l, 1.6)); }
    public static int levelOf(Skill s, long xp) {
        int lvl = 0; long acc = 0;
        while (lvl < s.maxLevel() && acc + need(lvl + 1) <= xp) { acc += need(lvl + 1); lvl++; }
        return lvl;
    }
    /** Adds XP, pays 100*level coins per level gained. Returns levels gained. */
    public int addXp(PlayerProfile p, Skill s, long amount) {
        if (amount <= 0) return 0;
        long now = p.add(s.key(), amount); int gained = levelOf(s, now) - levelOf(s, now - amount);
        for (int l = levelOf(s, now) - gained + 1; l <= levelOf(s, now); l++) eco.grant(p, 100L * l, "skill level");
        return gained;
    }
    public static int level(PlayerProfile p, Skill s) { return levelOf(s, p.get(s.key())); }
    /** Skill bonuses: +1 strength per combat level, +1 mining fortune*4 per mining level, etc. */
    public static double bonus(PlayerProfile p, Skill s) { return level(p, s) * (s == Skill.MINING || s == Skill.FARMING ? 4 : 1); }
}
