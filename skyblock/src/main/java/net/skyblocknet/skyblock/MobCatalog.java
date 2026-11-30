package net.skyblocknet.skyblock;
import java.util.*;
public final class MobCatalog {
    public record Drop(String item, int min, int max, double chance) {}
    public record MobType(String id, String name, int level, long hp, long damage, long coins, long combatXp, boolean boss, List<Drop> drops) {}
    public static final List<MobType> ALL = List.of(
        new MobType("zombie", "Graveyard Zombie", 1, 100, 10, 5, 12, false, List.of(new Drop("rotten_flesh", 1, 2, 1.0))),
        new MobType("skeleton", "Graveyard Skeleton", 1, 100, 12, 5, 12, false, List.of(new Drop("bone", 1, 2, 1.0), new Drop("string", 1, 1, 0.1))),
        new MobType("crypt_ghoul", "Crypt Ghoul", 5, 600, 40, 25, 40, false, List.of(new Drop("rotten_flesh", 2, 4, 1.0), new Drop("bone", 1, 3, 0.5))),
        new MobType("graveyard_horror", "Graveyard Horror", 10, 8000, 120, 500, 300, true, List.of(new Drop("bone", 5, 10, 1.0), new Drop("sword_045", 1, 1, 0.02))),
        new MobType("creeper", "Cave Creeper", 3, 200, 25, 8, 18, false, List.of(new Drop("gunpowder", 1, 3, 1.0))),
        new MobType("spider", "Cave Spider", 3, 160, 18, 8, 18, false, List.of(new Drop("string", 1, 3, 1.0))),
        new MobType("pigman", "Den Pigman", 8, 900, 70, 60, 70, false, List.of(new Drop("pork", 1, 3, 1.0), new Drop("gold_ingot", 1, 2, 0.3))),
        new MobType("magma_slime", "Magma Slime", 12, 1500, 90, 90, 110, false, List.of(new Drop("magma_cream", 1, 3, 1.0), new Drop("blaze_rod", 1, 1, 0.05))),
        new MobType("enderling", "Enderling", 20, 4000, 200, 250, 250, false, List.of(new Drop("ender_pearl", 1, 2, 1.0), new Drop("sword_085", 1, 1, 0.01))),
        new MobType("end_dragon", "Ender Warden", 60, 250000, 900, 20000, 5000, true, List.of(new Drop("ender_pearl", 8, 16, 1.0), new Drop("sword_098", 1, 1, 0.005))));
    public static Optional<MobType> find(String id) { return ALL.stream().filter(m -> m.id().equals(id)).findFirst(); }
}
