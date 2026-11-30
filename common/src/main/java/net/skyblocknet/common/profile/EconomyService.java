package net.skyblocknet.common.profile;
import java.util.*;
/** All coin movement goes through here: validated, overflow-safe, deadlock-free, logged. */
public final class EconomyService {
    public enum Result { OK, INSUFFICIENT, INVALID_AMOUNT, SAME_PLAYER, OVERFLOW }
    private final ProfileManager profiles;
    public EconomyService(ProfileManager pm) { profiles = pm; }

    public Result deposit(PlayerProfile p, long amt) { return move(p, amt, true); }
    public Result withdraw(PlayerProfile p, long amt) { return move(p, amt, false); }

    private Result move(PlayerProfile p, long amt, boolean toBank) {
        if (amt <= 0) return Result.INVALID_AMOUNT;
        synchronized (p) {
            long from = toBank ? p.wallet : p.bank, to = toBank ? p.bank : p.wallet;
            if (from < amt) return Result.INSUFFICIENT;
            if (to > Long.MAX_VALUE - amt) return Result.OVERFLOW;
            if (toBank) { p.wallet -= amt; p.bank += amt; } else { p.bank -= amt; p.wallet += amt; }
            p.log(new Transaction(System.currentTimeMillis(), toBank ? "DEPOSIT" : "WITHDRAW", amt, ""));
            return Result.OK;
        }
    }
    /** Wallet-to-wallet transfer. Locks both profiles in UUID order so concurrent A->B / B->A cannot deadlock. */
    public Result transfer(PlayerProfile a, PlayerProfile b, long amt) {
        if (amt <= 0) return Result.INVALID_AMOUNT;
        if (a == b || a.uuid.equals(b.uuid)) return Result.SAME_PLAYER;
        PlayerProfile first = a.uuid.compareTo(b.uuid) < 0 ? a : b, second = first == a ? b : a;
        synchronized (first) { synchronized (second) {
            if (a.wallet < amt) return Result.INSUFFICIENT;
            if (b.wallet > Long.MAX_VALUE - amt) return Result.OVERFLOW;
            a.wallet -= amt; b.wallet += amt; long now = System.currentTimeMillis();
            a.log(new Transaction(now, "SENT", amt, b.name())); b.log(new Transaction(now, "RECEIVED", amt, a.name()));
            return Result.OK;
        } }
    }
    /** System credit (rewards, quests). Rejects negatives so it can't be abused as a removal path. */
    public Result grant(PlayerProfile p, long amt, String reason) {
        if (amt <= 0) return Result.INVALID_AMOUNT;
        synchronized (p) { if (p.wallet > Long.MAX_VALUE - amt) return Result.OVERFLOW;
            p.wallet += amt; p.log(new Transaction(System.currentTimeMillis(), "GRANT", amt, reason)); return Result.OK; }
    }
    /** Charge for a purchase. Atomic check-and-subtract. */
    public Result charge(PlayerProfile p, long amt, String reason) {
        if (amt <= 0) return Result.INVALID_AMOUNT;
        synchronized (p) { if (p.wallet < amt) return Result.INSUFFICIENT;
            p.wallet -= amt; p.log(new Transaction(System.currentTimeMillis(), "CHARGE", amt, reason)); return Result.OK; }
    }
}
