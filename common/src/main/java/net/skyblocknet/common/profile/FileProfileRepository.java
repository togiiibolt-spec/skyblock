package net.skyblocknet.common.profile;
import java.nio.file.*; import java.util.*;
public final class FileProfileRepository implements ProfileRepository {
    private final Path dir;
    public FileProfileRepository(Path dir) throws java.io.IOException { this.dir = dir; Files.createDirectories(dir); }
    public Optional<PlayerProfile> load(UUID id) throws java.io.IOException {
        Path f = dir.resolve(id + ".profile");
        return Files.exists(f) ? Optional.of(PlayerProfile.deserialize(Files.readString(f))) : Optional.empty();
    }
    /** Atomic: write temp file then move, so a crash never leaves a half-written profile. */
    public void save(PlayerProfile p) throws java.io.IOException {
        Path tmp = dir.resolve(p.uuid + ".tmp"), f = dir.resolve(p.uuid + ".profile");
        Files.writeString(tmp, p.serialize());
        Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
