package net.skyblocknet.skyblock;
import net.skyblocknet.common.profile.*; import java.util.*;
/** Order-book bazaar. Items/coins are escrowed on order creation, so cancelling/filling can never duplicate either. */
public final class Bazaar {
    public enum Result { OK, INVALID, INSUFFICIENT, NO_LIQUIDITY, NOT_FOUND, LIMIT, UNKNOWN_PRODUCT }
    public static final int MAX_ORDERS = 14;
    public static final class Order { public final long id, price, seq; public final UUID owner; public final String product; public final boolean buy; public long qty;
        Order(long id, UUID o, String p, boolean b, long price, long qty, long seq) { this.id = id; owner = o; product = p; buy = b; this.price = price; this.qty = qty; this.seq = seq; } }
    private final EconomyService eco; private final Claims claims; private long nextId = 1;
    private final Map<String, List<Order>> buys = new HashMap<>(), sells = new HashMap<>();
    private final Map<UUID, Deque<String>> history = new HashMap<>();
    public Bazaar(EconomyService e, Claims c) { eco = e; claims = c; }
    public Claims claims() { return claims; }
    public static String category(String p) {
        if (List.of("wheat","carrot","potato","pumpkin","melon","sugar_cane","cactus","cocoa","mushroom","nether_wart").contains(p)) return "Farming";
        if (List.of("rotten_flesh","bone","string","gunpowder","ender_pearl","blaze_rod","magma_cream").contains(p)) return "Mob Drops";
        if (List.of("chicken","beef","pork","mutton","rabbit").contains(p)) return "Combat";
        if (p.equals("wood") || p.equals("clay") || p.equals("sand") || p.equals("gravel")) return "Building";
        return "Mining";
    }
    private boolean ok(String p) { return Collections.IDS.contains(p); }
    private List<Order> book(Map<String, List<Order>> m, String p) { return m.computeIfAbsent(p, k -> new ArrayList<>()); }
    private void log(UUID u, String s) { Deque<String> d = history.computeIfAbsent(u, k -> new ArrayDeque<>()); d.addFirst(s); while (d.size() > 50) d.removeLast(); }
    public synchronized List<String> history(UUID u) { return new ArrayList<>(history.getOrDefault(u, new ArrayDeque<>())); }
    private long open(UUID u) { long n = 0; for (var l : buys.values()) for (Order o : l) if (o.owner.equals(u)) n++; for (var l : sells.values()) for (Order o : l) if (o.owner.equals(u)) n++; return n; }
    private static Comparator<Order> BUY = Comparator.<Order>comparingLong(o -> -o.price).thenComparingLong(o -> o.seq);
    private static Comparator<Order> SELL = Comparator.<Order>comparingLong(o -> o.price).thenComparingLong(o -> o.seq);

    public synchronized Result placeSellOffer(PlayerProfile p, String product, long qty, long price) {
        if (!ok(product)) return Result.UNKNOWN_PRODUCT; if (qty <= 0 || price <= 0) return Result.INVALID;
        if (open(p.uuid) >= MAX_ORDERS) return Result.LIMIT;
        if (!p.take("item." + product, qty)) return Result.INSUFFICIENT;
        book(sells, product).add(new Order(nextId++, p.uuid, product, false, price, qty, nextId)); log(p.uuid, "SELL OFFER " + qty + "x " + product + " @" + price);
        match(product); return Result.OK;
    }
    public synchronized Result placeBuyOrder(PlayerProfile p, String product, long qty, long price) {
        if (!ok(product)) return Result.UNKNOWN_PRODUCT; if (qty <= 0 || price <= 0) return Result.INVALID;
        if (open(p.uuid) >= MAX_ORDERS) return Result.LIMIT;
        long total; try { total = Math.multiplyExact(qty, price); } catch (ArithmeticException e) { return Result.INVALID; }
        if (eco.charge(p, total, "bazaar buy order") != EconomyService.Result.OK) return Result.INSUFFICIENT;
        book(buys, product).add(new Order(nextId++, p.uuid, product, true, price, qty, nextId)); log(p.uuid, "BUY ORDER " + qty + "x " + product + " @" + price);
        match(product); return Result.OK;
    }
    private void match(String product) {
        List<Order> b = book(buys, product), s = book(sells, product);
        while (!b.isEmpty() && !s.isEmpty()) {
            Order bb = java.util.Collections.min(b, BUY), ss = java.util.Collections.min(s, SELL);
            if (bb.price < ss.price) break;
            long price = bb.seq < ss.seq ? bb.price : ss.price, q = Math.min(bb.qty, ss.qty);
            claims.addItem(bb.owner, product, q); claims.addCoins(bb.owner, (bb.price - price) * q); claims.addCoins(ss.owner, price * q);
            log(bb.owner, "FILLED BUY " + q + "x " + product + " @" + price); log(ss.owner, "FILLED SELL " + q + "x " + product + " @" + price);
            bb.qty -= q; ss.qty -= q; if (bb.qty == 0) b.remove(bb); if (ss.qty == 0) s.remove(ss);
        }
    }
    /** Buy immediately from the cheapest sell offers. All-or-nothing. */
    public synchronized Result instantBuy(PlayerProfile p, String product, long qty) {
        if (!ok(product)) return Result.UNKNOWN_PRODUCT; if (qty <= 0) return Result.INVALID;
        List<Order> s = new ArrayList<>(book(sells, product)); s.sort(SELL);
        long need = qty, cost = 0; for (Order o : s) { long t = Math.min(need, o.qty); cost += t * o.price; need -= t; if (need == 0) break; }
        if (need > 0) return Result.NO_LIQUIDITY;
        if (eco.charge(p, cost, "bazaar instant buy") != EconomyService.Result.OK) return Result.INSUFFICIENT;
        need = qty; for (Order o : s) { long t = Math.min(need, o.qty); claims.addCoins(o.owner, t * o.price); o.qty -= t; need -= t; if (o.qty == 0) book(sells, product).remove(o); if (need == 0) break; }
        p.add("item." + product, qty); log(p.uuid, "INSTANT BUY " + qty + "x " + product + " for " + cost); return Result.OK;
    }
    /** Sell immediately into the highest buy orders. All-or-nothing. */
    public synchronized Result instantSell(PlayerProfile p, String product, long qty) {
        if (!ok(product)) return Result.UNKNOWN_PRODUCT; if (qty <= 0) return Result.INVALID;
        List<Order> b = new ArrayList<>(book(buys, product)); b.sort(BUY);
        long need = qty, gain = 0; for (Order o : b) { long t = Math.min(need, o.qty); gain += t * o.price; need -= t; if (need == 0) break; }
        if (need > 0) return Result.NO_LIQUIDITY;
        if (!p.take("item." + product, qty)) return Result.INSUFFICIENT;
        need = qty; for (Order o : b) { long t = Math.min(need, o.qty); claims.addItem(o.owner, product, t); o.qty -= t; need -= t; if (o.qty == 0) book(buys, product).remove(o); if (need == 0) break; }
        eco.grant(p, gain, "bazaar instant sell"); log(p.uuid, "INSTANT SELL " + qty + "x " + product + " for " + gain); return Result.OK;
    }
    public synchronized Result cancel(PlayerProfile p, long orderId) {
        for (var m : List.of(buys, sells)) for (var l : m.values()) for (Order o : l) if (o.id == orderId) {
            if (!o.owner.equals(p.uuid)) return Result.NOT_FOUND;
            l.remove(o); if (o.buy) claims.addCoins(o.owner, o.qty * o.price); else claims.addItem(o.owner, o.product, o.qty); return Result.OK; }
        return Result.NOT_FOUND;
    }
    public synchronized OptionalLong bestSell(String p) { return book(sells, p).stream().mapToLong(o -> o.price).min(); }
    public synchronized OptionalLong bestBuy(String p) { return book(buys, p).stream().mapToLong(o -> o.price).max(); }
    synchronized List<String> dump() { List<String> o = new ArrayList<>(); o.add("N|" + nextId);
        for (var m : List.of(buys, sells)) for (var l : m.values()) for (Order x : l) o.add("O|" + x.id + "|" + x.owner + "|" + x.product + "|" + x.buy + "|" + x.price + "|" + x.qty + "|" + x.seq); return o; }
    synchronized void restore(List<String> lines) { buys.clear(); sells.clear(); for (String s : lines) { String[] p = s.split("\\|");
        if (p[0].equals("N")) nextId = Long.parseLong(p[1]); else if (p[0].equals("O")) { boolean b = Boolean.parseBoolean(p[4]);
            Order o = new Order(Long.parseLong(p[1]), UUID.fromString(p[2]), p[3], b, Long.parseLong(p[5]), Long.parseLong(p[6]), Long.parseLong(p[7])); book(b ? buys : sells, p[3]).add(o); } } }
}
