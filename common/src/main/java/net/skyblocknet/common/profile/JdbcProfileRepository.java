package net.skyblocknet.common.profile;
import java.sql.*; import java.util.*;
/** Works with any JDBC driver on the classpath (sqlite, mysql, mariadb, postgresql). Uses portable SQL. */
public final class JdbcProfileRepository implements ProfileRepository {
    private final String url, user, pass;
    public JdbcProfileRepository(String url, String user, String pass) throws SQLException {
        this.url = url; this.user = user; this.pass = pass;
        try (Connection c = conn(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS profiles (uuid VARCHAR(36) PRIMARY KEY, data TEXT NOT NULL)");
        }
    }
    private Connection conn() throws SQLException { return user == null ? DriverManager.getConnection(url) : DriverManager.getConnection(url, user, pass); }
    public Optional<PlayerProfile> load(UUID id) throws SQLException {
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement("SELECT data FROM profiles WHERE uuid=?")) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(PlayerProfile.deserialize(rs.getString(1))) : Optional.empty(); }
        }
    }
    public void save(PlayerProfile p) throws SQLException {
        String data = p.serialize();
        try (Connection c = conn()) {
            c.setAutoCommit(false);
            try (PreparedStatement up = c.prepareStatement("UPDATE profiles SET data=? WHERE uuid=?")) {
                up.setString(1, data); up.setString(2, p.uuid.toString());
                if (up.executeUpdate() == 0) try (PreparedStatement in = c.prepareStatement("INSERT INTO profiles(uuid,data) VALUES(?,?)")) {
                    in.setString(1, p.uuid.toString()); in.setString(2, data); in.executeUpdate(); }
            }
            c.commit();
        }
    }
}
