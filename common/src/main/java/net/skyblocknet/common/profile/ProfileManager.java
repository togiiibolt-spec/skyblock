package net.skyblocknet.common.profile;
import java.util.*; import java.util.concurrent.*;
/** Cache + autosave. Call load() on join, unload() on quit, flushDirty() from a scheduled task. */
public final class ProfileManager {
    private final ProfileRepository repo; private final ConcurrentHashMap<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();
    public ProfileManager(ProfileRepository repo) { this.repo = repo; }
    public PlayerProfile load(UUID id, String name) {
        return cache.computeIfAbsent(id, k -> { try { PlayerProfile p = repo.load(k).orElseGet(() -> new PlayerProfile(k, name));
            if (!p.name().equals(name)) p.setName(name); return p; } catch (Exception e) { throw new RuntimeException("profile load failed", e); } });
    }
    public Optional<PlayerProfile> get(UUID id) { return Optional.ofNullable(cache.get(id)); }
    public void unload(UUID id) { PlayerProfile p = cache.remove(id); if (p != null) saveQuiet(p); }
    public void flushDirty() { for (PlayerProfile p : cache.values()) if (p.dirty()) saveQuiet(p); }
    private void saveQuiet(PlayerProfile p) {
        try { p.dirty = false; repo.save(p); } catch (Exception e) { p.dirty = true; System.err.println("save failed for " + p.uuid + ": " + e); }
    }
}
