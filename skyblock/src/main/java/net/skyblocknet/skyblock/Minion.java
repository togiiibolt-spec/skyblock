package net.skyblocknet.skyblock;
/** One placed minion. Production is computed lazily from timestamps, so offline generation costs nothing per tick. */
public final class Minion {
    public static final int MAX_TIER = 11;
    public final MinionType type; private int tier = 1; private long lastTick, stored, fuelUntil; private double fuelMult = 1;
    public Minion(MinionType t, long now) { type = t; lastTick = now; }
    public int tier() { return tier; }
    public synchronized long stored() { return stored; }
    public double secondsPerItem() { return type.baseSeconds() * 2 * (1 - 0.0545 * (tier - 1)); }
    public long capacity() { return 64L * (2 + tier); }
    public synchronized boolean upgrade(int maxAllowedTier) { if (tier >= MAX_TIER || tier >= maxAllowedTier) return false; tier++; return true; }
    public synchronized void setFuel(double mult, long untilMs) { fuelMult = mult; fuelUntil = untilMs; }
    /** Advances production to `now`. Returns items produced (limited by storage; when full, time is not banked). */
    public synchronized long update(long now) {
        if (now <= lastTick) return 0;
        double boosted = Math.max(0, Math.min(now, fuelUntil) - lastTick) / 1000.0, normal = (now - lastTick) / 1000.0 - boosted;
        double eff = boosted * fuelMult + normal, sec = secondsPerItem();
        long whole = (long) Math.floor(eff / sec), room = capacity() - stored;
        if (whole >= room) { stored += room; lastTick = now; return room; }
        stored += whole; lastTick = now - (long) ((eff - whole * sec) * 1000 / (boosted > 0 ? fuelMult : 1)); return whole;
    }
    public synchronized long takeAll() { long s = stored; stored = 0; return s; }
    public synchronized String serialize() { return type.id() + "," + tier + "," + lastTick + "," + stored + "," + fuelUntil + "," + fuelMult; }
    public static Minion parse(String s) { String[] p = s.split(","); Minion m = new Minion(MinionType.find(p[0]).orElseThrow(), Long.parseLong(p[2]));
        m.tier = Integer.parseInt(p[1]); m.stored = Long.parseLong(p[3]); m.fuelUntil = Long.parseLong(p[4]); m.fuelMult = Double.parseDouble(p[5]); return m; }
}
