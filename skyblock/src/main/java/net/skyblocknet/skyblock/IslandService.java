package net.skyblocknet.skyblock;
import java.util.*;
public final class IslandService {
    public static final class Island { public final long id; public final UUID owner; public final int slot; public int sizeLevel; public boolean visitorsAllowed = true; public final Set<UUID> members = new LinkedHashSet<>();
        Island(long id, UUID o, int slot) { this.id = id; owner = o; this.slot = slot; }
        public int borderRadius() { return 80 + 40 * sizeLevel; }
        /** Island origin: 1000-block grid starting at z=10000, so islands never overlap each other or the hub areas (x 0..1600, z 0..1200). */
        public int originX() { return (slot % 1000) * 1000; } public int originZ() { return 10_000 + (slot / 1000) * 1000; } }
    public static final int MAX_SIZE_LEVEL = 5;
    private final Map<UUID, Island> byOwner = new HashMap<>(); private final Map<UUID, UUID> memberToOwner = new HashMap<>(); private int nextSlot = 0; private long nextId = 1;
    public synchronized Optional<Island> create(UUID owner) { if (byOwner.containsKey(owner) || memberToOwner.containsKey(owner)) return Optional.empty();
        Island i = new Island(nextId++, owner, nextSlot++); byOwner.put(owner, i); return Optional.of(i); }
    public synchronized boolean delete(UUID owner) { Island i = byOwner.remove(owner); if (i == null) return false; for (UUID m : i.members) memberToOwner.remove(m); return true; }
    public synchronized Optional<Island> of(UUID player) { Island i = byOwner.get(player); if (i != null) return Optional.of(i); UUID o = memberToOwner.get(player); return o == null ? Optional.empty() : Optional.ofNullable(byOwner.get(o)); }
    public synchronized boolean addMember(UUID owner, UUID who) { Island i = byOwner.get(owner); if (i == null || i.members.size() >= 5 || of(who).isPresent()) return false; i.members.add(who); memberToOwner.put(who, owner); return true; }
    public synchronized boolean kick(UUID owner, UUID who) { Island i = byOwner.get(owner); if (i == null || !i.members.remove(who)) return false; memberToOwner.remove(who); return true; }
    public synchronized boolean setVisitors(UUID owner, boolean allowed) { Island i = byOwner.get(owner); if (i == null) return false; i.visitorsAllowed = allowed; return true; }
    public synchronized boolean canVisit(UUID visitor, UUID target) { return of(target).map(i -> i.visitorsAllowed || i.owner.equals(visitor) || i.members.contains(visitor)).orElse(false); }
    /** Build/break permission: only the owner and members, only inside their own island border. Visitors cannot grief. */
    public synchronized boolean canBuild(UUID p, int x, int z) { return of(p).map(i -> Math.abs(x - i.originX()) <= i.borderRadius() && Math.abs(z - i.originZ()) <= i.borderRadius()).orElse(false); }
    public static long upgradeCost(int fromLevel) { return 50_000L * (fromLevel + 1) * (fromLevel + 1); }
    public synchronized boolean upgradeSize(UUID owner, net.skyblocknet.common.profile.PlayerProfile p, net.skyblocknet.common.profile.EconomyService eco) {
        Island i = byOwner.get(owner); if (i == null || i.sizeLevel >= MAX_SIZE_LEVEL) return false;
        if (eco.charge(p, upgradeCost(i.sizeLevel), "island upgrade") != net.skyblocknet.common.profile.EconomyService.Result.OK) return false; i.sizeLevel++; return true; }
    synchronized List<String> dump() { List<String> o = new ArrayList<>(); o.add("N|" + nextSlot + "|" + nextId);
        for (Island i : byOwner.values()) { StringBuilder m = new StringBuilder(); for (UUID u : i.members) m.append(u).append(','); o.add("S|" + i.id + "|" + i.owner + "|" + i.slot + "|" + i.sizeLevel + "|" + i.visitorsAllowed + "|" + m); } return o; }
    synchronized void restore(List<String> lines) { byOwner.clear(); memberToOwner.clear(); for (String s : lines) { String[] p = s.split("\\|", -1);
        if (p[0].equals("N")) { nextSlot = Integer.parseInt(p[1]); nextId = Long.parseLong(p[2]); } else if (p[0].equals("S")) { Island i = new Island(Long.parseLong(p[1]), UUID.fromString(p[2]), Integer.parseInt(p[3]));
            i.sizeLevel = Integer.parseInt(p[4]); i.visitorsAllowed = Boolean.parseBoolean(p[5]); for (String m : p[6].split(",")) if (!m.isEmpty()) { UUID u = UUID.fromString(m); i.members.add(u); memberToOwner.put(u, i.owner); } byOwner.put(i.owner, i); } } }
}
