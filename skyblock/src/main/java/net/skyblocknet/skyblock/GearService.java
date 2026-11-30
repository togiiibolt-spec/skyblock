package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*;
public final class GearService {
    public enum Result { OK, INVALID, INSUFFICIENT, NOT_APPLICABLE, TOO_HIGH, NOT_AN_UPGRADE }
    private final EconomyService eco; public GearService(EconomyService e) { eco = e; }
    public static long reforgeCost(ItemInstance i) { long r = i.def.rarity().ordinal() + 1; return 1000 * r * r; }
    public Result reforge(PlayerProfile p, ItemInstance i, Reforge r) {
        if (r == Reforge.NONE) return Result.INVALID; boolean ok = i.def.type().equals("sword") ? r.weapon : r.armor; if (!ok) return Result.NOT_APPLICABLE; if (i.reforge == r) return Result.NOT_AN_UPGRADE;
        if (eco.charge(p, reforgeCost(i), "reforge") != EconomyService.Result.OK) return Result.INSUFFICIENT; i.reforge = r; return Result.OK; }
    public Result enchant(PlayerProfile p, ItemInstance i, Enchant e, int level) {
        if (level < 1) return Result.INVALID; if (!e.appliesTo(i.def.type())) return Result.NOT_APPLICABLE; if (level > e.max) return Result.TOO_HIGH;
        if (i.enchants.getOrDefault(e, 0) >= level) return Result.NOT_AN_UPGRADE;
        if (eco.charge(p, e.costPerLevel * level, "enchant") != EconomyService.Result.OK) return Result.INSUFFICIENT; i.enchants.put(e, level); return Result.OK; }
}
