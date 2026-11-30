package net.skyblocknet.common;
import net.skyblocknet.common.profile.EconomyService; import net.skyblocknet.common.profile.EconomyService.Result;
import net.skyblocknet.common.items.*; import net.skyblocknet.common.profile.*;
import java.nio.file.*; import java.util.*; import java.util.concurrent.*;
public class Tests {
    static int fails = 0;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("sbn"); ProfileManager pm = new ProfileManager(new FileProfileRepository(dir));
        EconomyService eco = new EconomyService(pm);
        PlayerProfile x = pm.load(UUID.randomUUID(), "X"), y = pm.load(UUID.randomUUID(), "Y");
        check("grant", eco.grant(x, 1000, "t") == Result.OK && x.wallet() == 1000);
        check("negative rejected", eco.deposit(x, -5) == Result.INVALID_AMOUNT && eco.grant(x, -5, "t") == Result.INVALID_AMOUNT);
        check("zero rejected", eco.withdraw(x, 0) == Result.INVALID_AMOUNT);
        check("deposit", eco.deposit(x, 400) == Result.OK && x.wallet() == 600 && x.bank() == 400);
        check("overdraw bank", eco.withdraw(x, 401) == Result.INSUFFICIENT && x.bank() == 400);
        check("withdraw", eco.withdraw(x, 100) == Result.OK && x.bank() == 300 && x.wallet() == 700);
        check("self transfer", eco.transfer(x, x, 1) == Result.SAME_PLAYER);
        check("transfer", eco.transfer(x, y, 200) == Result.OK && x.wallet() == 500 && y.wallet() == 200);
        check("transfer insufficient", eco.transfer(y, x, 999) == Result.INSUFFICIENT && y.wallet() == 200);
        PlayerProfile r = pm.load(UUID.randomUUID(), "R"); eco.grant(r, Long.MAX_VALUE - 1, "t");
        check("overflow guard", eco.grant(r, 5, "t") == Result.OVERFLOW);
        PlayerProfile p = pm.load(UUID.randomUUID(), "P"), q = pm.load(UUID.randomUUID(), "Q");
        eco.grant(p, 100_000, "t"); eco.grant(q, 100_000, "t");
        ExecutorService ex = Executors.newFixedThreadPool(8); List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < 8; i++) { final boolean d = i % 2 == 0;
            fs.add(ex.submit(() -> { for (int k = 0; k < 5000; k++) { if (d) eco.transfer(p, q, 7); else eco.transfer(q, p, 11); } })); }
        for (Future<?> f : fs) f.get(20, TimeUnit.SECONDS); ex.shutdown();
        check("concurrent conservation", p.wallet() + q.wallet() == 200_000 && p.wallet() >= 0 && q.wallet() >= 0);
        pm.flushDirty(); UUID id = x.uuid; pm.unload(id);
        PlayerProfile re = new ProfileManager(new FileProfileRepository(dir)).load(id, "X");
        check("persistence", re.wallet() == 500 && re.bank() == 300 && !re.history().isEmpty());
        ItemDefinition s = new ItemDefinition("test_blade", "Test Blade", Rarity.LEGENDARY, "sword",
            Map.of(Stat.DAMAGE, 250.0, Stat.STRENGTH, 150.0, Stat.CRIT_DAMAGE, 80.0), "Lightning Strike", 10);
        check("item lore", s.lore().contains("§7Crit Damage: §c+80%") && s.lore().contains("§7Damage: §c+250"));
        System.out.println(fails == 0 ? "ALL TESTS PASSED" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
