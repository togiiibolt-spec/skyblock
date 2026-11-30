package net.skyblocknet.skyblock;
import java.util.*;
public final class PartyService {
    public static final int MAX = 5;
    public static final class Party { public UUID leader; public final List<UUID> members = new ArrayList<>(); }
    private final Map<UUID, Party> of = new HashMap<>(); private final Map<UUID, Party> invites = new HashMap<>();
    public synchronized Party create(UUID leader) { if (of.containsKey(leader)) return of.get(leader); Party p = new Party(); p.leader = leader; p.members.add(leader); of.put(leader, p); return p; }
    public synchronized Optional<Party> of(UUID u) { return Optional.ofNullable(of.get(u)); }
    public synchronized boolean invite(UUID leader, UUID target) { Party p = of.get(leader); if (p == null || !p.leader.equals(leader) || of.containsKey(target) || p.members.size() >= MAX) return false; invites.put(target, p); return true; }
    public synchronized boolean hasInvite(UUID u) { return invites.containsKey(u); }
    public synchronized boolean accept(UUID target) { Party p = invites.remove(target); if (p == null || p.members.size() >= MAX || of.containsKey(target) || !of.containsValue(p)) return false; p.members.add(target); of.put(target, p); return true; }
    public synchronized void leave(UUID u) { Party p = of.remove(u); if (p == null) return; p.members.remove(u);
        if (p.members.isEmpty()) return; if (p.leader.equals(u)) p.leader = p.members.get(0); }
}
