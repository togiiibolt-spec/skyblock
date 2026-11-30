package net.skyblocknet.skyblock;
import java.nio.file.*; import java.util.*;
/** Saves/loads Bazaar, Auction House, claims, islands and minions in one file, atomically (temp file + move). */
public final class WorldState {
    private final Bazaar bz; private final AuctionHouse ah; private final Claims bzClaims, ahClaims; private final IslandService islands; private final MinionStore minions;
    public WorldState(Bazaar bz, Claims bzClaims, AuctionHouse ah, Claims ahClaims, IslandService is, MinionStore ms) { this.bz = bz; this.bzClaims = bzClaims; this.ah = ah; this.ahClaims = ahClaims; islands = is; minions = ms; }
    private static void section(StringBuilder sb, String name, List<String> lines) { sb.append("[").append(name).append("]\n"); lines.forEach(l -> sb.append(l).append('\n')); }
    public void save(Path f) throws java.io.IOException {
        StringBuilder sb = new StringBuilder(); section(sb, "bazaar", bz.dump()); section(sb, "bazaar_claims", bzClaims.dump()); section(sb, "auctions", ah.dump());
        section(sb, "auction_claims", ahClaims.dump()); section(sb, "islands", islands.dump()); section(sb, "minions", minions.dump());
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp"); Files.writeString(tmp, sb.toString()); Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
    public void load(Path f) throws java.io.IOException {
        if (!Files.exists(f)) return; Map<String, List<String>> sec = new HashMap<>(); String cur = null;
        for (String l : Files.readAllLines(f)) { if (l.startsWith("[") && l.endsWith("]")) { cur = l.substring(1, l.length() - 1); sec.put(cur, new ArrayList<>()); } else if (cur != null && !l.isEmpty()) sec.get(cur).add(l); }
        bz.restore(sec.getOrDefault("bazaar", List.of())); bzClaims.restore(sec.getOrDefault("bazaar_claims", List.of())); ah.restore(sec.getOrDefault("auctions", List.of()));
        ahClaims.restore(sec.getOrDefault("auction_claims", List.of())); islands.restore(sec.getOrDefault("islands", List.of())); minions.restore(sec.getOrDefault("minions", List.of())); }
}
