package net.skyblocknet.skyblock;
import java.util.*;
public record MinionType(String id, String name, String item, int baseSeconds, Skill skill) {
    public static final List<MinionType> ALL;
    static {
        String[][] d = {
          {"cobblestone","Cobblestone","cobblestone","14","MINING"},{"coal","Coal","coal","15","MINING"},{"iron","Iron","iron_ingot","17","MINING"},
          {"gold","Gold","gold_ingot","22","MINING"},{"diamond","Diamond","diamond","29","MINING"},{"emerald","Emerald","emerald","28","MINING"},
          {"redstone","Redstone","redstone","29","MINING"},{"lapis","Lapis","lapis","29","MINING"},{"quartz","Quartz","quartz","22","MINING"},
          {"obsidian","Obsidian","obsidian","45","MINING"},{"gravel","Gravel","gravel","26","MINING"},{"sand","Sand","sand","26","MINING"},
          {"clay","Clay","clay","32","MINING"},{"ice","Ice","ice","14","MINING"},{"snow","Snow","snow","13","MINING"},
          {"wheat","Wheat","wheat","15","FARMING"},{"carrot","Carrot","carrot","20","FARMING"},{"potato","Potato","potato","20","FARMING"},
          {"pumpkin","Pumpkin","pumpkin","32","FARMING"},{"melon","Melon","melon","24","FARMING"},{"sugar_cane","Sugar Cane","sugar_cane","21","FARMING"},
          {"cactus","Cactus","cactus","27","FARMING"},{"cocoa","Cocoa","cocoa","27","FARMING"},{"mushroom","Mushroom","mushroom","26","FARMING"},
          {"nether_wart","Nether Wart","nether_wart","50","FARMING"},{"wood","Wood","wood","48","FORAGING"},{"chicken","Chicken","chicken","26","FARMING"},
          {"cow","Cow","beef","26","FARMING"},{"pig","Pig","pork","26","FARMING"},{"sheep","Sheep","mutton","24","FARMING"},{"rabbit","Rabbit","rabbit","26","FARMING"},
          {"zombie","Zombie","rotten_flesh","26","COMBAT"},{"skeleton","Skeleton","bone","26","COMBAT"},{"spider","Spider","string","26","COMBAT"},
          {"creeper","Creeper","gunpowder","27","COMBAT"},{"enderman","Enderman","ender_pearl","32","COMBAT"},{"blaze","Blaze","blaze_rod","33","COMBAT"},
          {"magma","Magma Cube","magma_cream","32","COMBAT"}};
        List<MinionType> l = new ArrayList<>();
        for (String[] r : d) l.add(new MinionType(r[0], r[1], r[2], Integer.parseInt(r[3]), Skill.valueOf(r[4])));
        ALL = java.util.Collections.unmodifiableList(l);
    }
    public static Optional<MinionType> find(String id) { return ALL.stream().filter(t -> t.id.equals(id)).findFirst(); }
}
