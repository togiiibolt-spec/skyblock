package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class MobService {
    private final EconomyService eco; private final SkillService skills; private final QuestService quests;
    public MobService(EconomyService e, SkillService s, QuestService q) { eco = e; skills = s; quests = q; }
    /** Magic find raises only RARE drops (chance < 10%); guaranteed drops are unaffected. Chance capped at 100%. */
    public static Map<String, Long> roll(MobCatalog.MobType m, int magicFind, Random rng) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (MobCatalog.Drop d : m.drops()) { double c = d.chance() < 0.1 ? Math.min(1.0, d.chance() * (1 + magicFind / 100.0)) : d.chance();
            if (rng.nextDouble() < c) out.merge(d.item(), (long) (d.min() + rng.nextInt(d.max() - d.min() + 1)), Long::sum); }
        return out; }
    public Map<String, Long> kill(PlayerProfile p, String mobId, int magicFind, Random rng) {
        MobCatalog.MobType m = MobCatalog.find(mobId).orElse(null); if (m == null) return Map.of();
        eco.grant(p, m.coins(), "kill " + mobId); skills.addXp(p, Skill.COMBAT, m.combatXp()); Map<String, Long> drops = roll(m, magicFind, rng);
        drops.forEach((k, v) -> { p.add("item." + k, v); Collections.add(p, k, v); }); quests.event(p, "KILL", mobId, 1); p.add("stat.kills." + mobId, 1); return drops; }
}
