package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*; import java.util.function.LongSupplier;
public final class AuctionHouse {
    public enum Result { OK, INVALID, INSUFFICIENT, NOT_FOUND, ENDED, OWN_AUCTION, BID_TOO_LOW, HAS_BIDS, NOT_BIN, IS_BIN }
    public static final class Auction { public final long id, startPrice, endTime, qty; public final UUID seller; public final String item; public final boolean bin;
        public UUID topBidder; public long topBid; public boolean settled;
        Auction(long id, UUID s, String item, long qty, long price, boolean bin, long end) { this.id = id; seller = s; this.item = item; this.qty = qty; startPrice = price; this.bin = bin; endTime = end; } }
    private final EconomyService eco; private final Claims claims; private final LongSupplier clock; private long nextId = 1;
    private final Map<Long, Auction> auctions = new LinkedHashMap<>(); private final Map<UUID, Deque<String>> history = new HashMap<>();
    public AuctionHouse(EconomyService e, Claims c, LongSupplier clock) { eco = e; claims = c; this.clock = clock; }
    private void log(UUID u, String s) { Deque<String> d = history.computeIfAbsent(u, k -> new ArrayDeque<>()); d.addFirst(s); while (d.size() > 50) d.removeLast(); }
    public synchronized List<String> history(UUID u) { return new ArrayList<>(history.getOrDefault(u, new ArrayDeque<>())); }
    public synchronized long create(PlayerProfile seller, String item, long qty, long price, boolean bin, long durationMs) {
        if (qty <= 0 || price <= 0 || durationMs <= 0) return -1;
        if (!seller.take("item." + item, qty)) return -2;
        Auction a = new Auction(nextId++, seller.uuid, item, qty, price, bin, clock.getAsLong() + durationMs); auctions.put(a.id, a);
        log(seller.uuid, "LISTED " + qty + "x " + item + (bin ? " BIN " : " start ") + price); return a.id;
    }
    public synchronized Result buyNow(PlayerProfile buyer, long id) {
        settleExpired(); Auction a = auctions.get(id); if (a == null || a.settled) return Result.NOT_FOUND;
        if (!a.bin) return Result.NOT_BIN; if (a.seller.equals(buyer.uuid)) return Result.OWN_AUCTION;
        if (clock.getAsLong() >= a.endTime) return Result.ENDED;
        if (eco.charge(buyer, a.startPrice, "auction buy") != EconomyService.Result.OK) return Result.INSUFFICIENT;
        a.settled = true; claims.addCoins(a.seller, a.startPrice); buyer.add("item." + a.item, a.qty);
        log(buyer.uuid, "BOUGHT " + a.qty + "x " + a.item + " for " + a.startPrice); log(a.seller, "SOLD " + a.qty + "x " + a.item + " for " + a.startPrice); return Result.OK;
    }
    public static long minNextBid(Auction a) { return a.topBidder == null ? a.startPrice : a.topBid + Math.max(1, a.topBid / 20); }
    public synchronized Result bid(PlayerProfile bidder, long id, long amount) {
        settleExpired(); Auction a = auctions.get(id); if (a == null || a.settled) return Result.NOT_FOUND;
        if (a.bin) return Result.IS_BIN; if (a.seller.equals(bidder.uuid)) return Result.OWN_AUCTION;
        if (clock.getAsLong() >= a.endTime) return Result.ENDED; if (amount < minNextBid(a)) return Result.BID_TOO_LOW;
        if (eco.charge(bidder, amount, "auction bid") != EconomyService.Result.OK) return Result.INSUFFICIENT;
        if (a.topBidder != null) claims.addCoins(a.topBidder, a.topBid);   // refund outbid player
        a.topBidder = bidder.uuid; a.topBid = amount; log(bidder.uuid, "BID " + amount + " on #" + id); return Result.OK;
    }
    public synchronized Result cancel(PlayerProfile seller, long id) {
        Auction a = auctions.get(id); if (a == null || a.settled || !a.seller.equals(seller.uuid)) return Result.NOT_FOUND;
        if (a.topBidder != null) return Result.HAS_BIDS; a.settled = true; claims.addItem(a.seller, a.item, a.qty); return Result.OK;
    }
    /** Resolves ended auctions: winner gets item, seller gets coins; unsold items return to seller's claim box. */
    public synchronized void settleExpired() {
        long now = clock.getAsLong();
        for (Auction a : auctions.values()) if (!a.settled && now >= a.endTime) {
            a.settled = true;
            if (a.topBidder != null) { claims.addItem(a.topBidder, a.item, a.qty); claims.addCoins(a.seller, a.topBid); log(a.seller, "SOLD " + a.item + " for " + a.topBid); }
            else claims.addItem(a.seller, a.item, a.qty);
        }
    }
    public synchronized List<Auction> search(String text, String sort) {
        settleExpired(); List<Auction> l = new ArrayList<>();
        for (Auction a : auctions.values()) if (!a.settled && (text == null || a.item.contains(text.toLowerCase()))) l.add(a);
        if ("price".equals(sort)) l.sort(Comparator.comparingLong(a -> a.topBidder == null ? a.startPrice : a.topBid));
        else if ("ending".equals(sort)) l.sort(Comparator.comparingLong(a -> a.endTime));
        return l;
    }
    public Claims claims() { return claims; }
    synchronized List<String> dump() { List<String> o = new ArrayList<>(); o.add("N|" + nextId);
        for (Auction a : auctions.values()) o.add("A|" + a.id + "|" + a.seller + "|" + a.item + "|" + a.qty + "|" + a.startPrice + "|" + a.bin + "|" + a.endTime + "|" + (a.topBidder == null ? "-" : a.topBidder) + "|" + a.topBid + "|" + a.settled); return o; }
    synchronized void restore(List<String> lines) { auctions.clear(); for (String s : lines) { String[] p = s.split("\\|");
        if (p[0].equals("N")) nextId = Long.parseLong(p[1]); else if (p[0].equals("A")) { Auction a = new Auction(Long.parseLong(p[1]), UUID.fromString(p[2]), p[3], Long.parseLong(p[4]), Long.parseLong(p[5]), Boolean.parseBoolean(p[6]), Long.parseLong(p[7]));
            if (!p[8].equals("-")) a.topBidder = UUID.fromString(p[8]); a.topBid = Long.parseLong(p[9]); a.settled = Boolean.parseBoolean(p[10]); auctions.put(a.id, a); } } }
}
