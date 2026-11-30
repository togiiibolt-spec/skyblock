package net.skyblocknet.common.profile;
import java.util.*;
/** Mutable profile. All balance changes must go through EconomyService (it holds the profile lock). */
public final class PlayerProfile {
    public final UUID uuid;
    private String name;
    long wallet, bank;
    long xp;
    final Deque<Transaction> history = new ArrayDeque<>();
    volatile boolean dirty;
    /** Generic persistent counters: skill.X, coll.X, item.X (virtual stash). Thread-safe via profile lock. */
    final Map<String, Long> kv = new HashMap<>();
    public synchronized long get(String k) { return kv.getOrDefault(k, 0L); }
    /** Adds delta (may be negative only via take()). Returns the new value. */
    public synchronized long add(String k, long d) {
        if (d < 0) throw new IllegalArgumentException("use take()");
        long v = get(k); if (v > Long.MAX_VALUE - d) throw new ArithmeticException("overflow");
        kv.put(k, v + d); dirty = true; return v + d; }
    public synchronized boolean take(String k, long amt) {
        if (amt <= 0 || get(k) < amt) return false; kv.put(k, get(k) - amt); dirty = true; return true; }
    /** Persistent string values (e.g. owned gear). Keys must not contain '='; values are single-line. */
    final Map<String, String> sv = new HashMap<>();
    public synchronized String getStr(String k) { return sv.get(k); }
    public synchronized void putStr(String k, String v) { sv.put(k, v.replace("\n", " ")); dirty = true; }
    public synchronized Map<String, Long> snapshot() { return new TreeMap<>(kv); }
    public static final int HISTORY_MAX = 50;

    public PlayerProfile(UUID uuid, String name) { this.uuid = uuid; this.name = name; }
    public synchronized String name() { return name; }
    public synchronized void setName(String n) { name = n; dirty = true; }
    public synchronized long wallet() { return wallet; }
    public synchronized long bank() { return bank; }
    public synchronized long xp() { return xp; }
    public synchronized List<Transaction> history() { return new ArrayList<>(history); }
    public boolean dirty() { return dirty; }
    synchronized void log(Transaction t) { history.addFirst(t); while (history.size() > HISTORY_MAX) history.removeLast(); dirty = true; }

    public synchronized String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append("uuid=").append(uuid).append('\n').append("name=").append(name).append('\n')
          .append("wallet=").append(wallet).append('\n').append("bank=").append(bank).append('\n')
          .append("xp=").append(xp).append('\n');
        for (Map.Entry<String, Long> e : new TreeMap<>(kv).entrySet()) if (e.getValue() != 0) sb.append("kv.").append(e.getKey()).append('=').append(e.getValue()).append('\n');
        for (Map.Entry<String, String> e : new TreeMap<>(sv).entrySet()) sb.append("sv.").append(e.getKey()).append('=').append(e.getValue()).append('\n');
        for (Transaction t : history) sb.append("tx=").append(t.encode()).append('\n');
        return sb.toString();
    }
    public static PlayerProfile deserialize(String data) {
        Map<String, String> m = new HashMap<>(); List<Transaction> tx = new ArrayList<>();
        for (String line : data.split("\n")) { int i = line.indexOf('='); if (i < 0) continue;
            String k = line.substring(0, i), v = line.substring(i + 1);
            if (k.equals("tx")) tx.add(Transaction.decode(v)); else m.put(k, v); }
        Map<String, Long> kvs = new HashMap<>();
        for (var e : m.entrySet()) if (e.getKey().startsWith("kv.")) kvs.put(e.getKey().substring(3), Long.parseLong(e.getValue()));
        PlayerProfile p = new PlayerProfile(UUID.fromString(m.get("uuid")), m.getOrDefault("name", "?"));
        p.wallet = Long.parseLong(m.getOrDefault("wallet", "0")); p.bank = Long.parseLong(m.getOrDefault("bank", "0"));
        p.xp = Long.parseLong(m.getOrDefault("xp", "0")); p.kv.putAll(kvs); for (var e : m.entrySet()) if (e.getKey().startsWith("sv.")) p.sv.put(e.getKey().substring(3), e.getValue()); for (Transaction t : tx) p.history.addLast(t);
        return p;
    }
}
