package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
public final class QuestService {
    public record Quest(String id, String name, String type, String target, long amount, long coins, Skill skill, long skillXp, String rewardItem) {}
    public static final List<Quest> ALL = List.of(
        new Quest("kill_zombies", "Graveyard Cleanup", "KILL", "zombie", 20, 500, Skill.COMBAT, 150, null),
        new Quest("kill_skeletons", "Bone Collector", "KILL", "skeleton", 20, 500, Skill.COMBAT, 150, null),
        new Quest("mine_cobble", "Cobble Collector", "COLLECT", "cobblestone", 100, 300, Skill.MINING, 100, null),
        new Quest("mine_coal", "Into the Coal Mine", "COLLECT", "coal", 64, 400, Skill.MINING, 120, null),
        new Quest("farm_wheat", "Wheat Farmer", "COLLECT", "wheat", 64, 300, Skill.FARMING, 100, null),
        new Quest("first_descent", "First Descent", "DUNGEON", "enter", 1, 2000, Skill.COMBAT, 500, "sword_000"));
    private final EconomyService eco; private final SkillService skills;
    public QuestService(EconomyService e, SkillService s) { eco = e; skills = s; }
    public static long progress(PlayerProfile p, Quest q) { return Math.min(q.amount(), p.get("quest." + q.id())); }
    public static boolean done(PlayerProfile p, Quest q) { return p.get("quest." + q.id() + ".done") > 0; }
    /** Feed a game event. Returns quests completed by it; rewards are paid exactly once. */
    public List<Quest> event(PlayerProfile p, String type, String target, long amt) {
        List<Quest> completed = new ArrayList<>();
        for (Quest q : ALL) if (q.type().equals(type) && q.target().equals(target) && amt > 0) synchronized (p) {
            if (done(p, q)) continue; long now = p.add("quest." + q.id(), amt);
            if (now >= q.amount()) { p.add("quest." + q.id() + ".done", 1); eco.grant(p, q.coins(), "quest"); skills.addXp(p, q.skill(), q.skillXp());
                if (q.rewardItem() != null) p.add("item." + q.rewardItem(), 1); completed.add(q); } }
        return completed;
    }
}
