package net.skyblocknet.common.profile;
import java.util.*;
/** Storage abstraction. Implementations: FileProfileRepository (dev), JdbcProfileRepository (SQLite/MySQL/PostgreSQL). */
public interface ProfileRepository {
    Optional<PlayerProfile> load(UUID id) throws Exception;
    void save(PlayerProfile p) throws Exception;
}
