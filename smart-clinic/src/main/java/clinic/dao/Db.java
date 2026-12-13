package clinic.dao;

import clinic.exception.DataAccessException;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

/** JDBC plumbing (Lectures 17-20): DriverManager connections + small lambda helpers so DAOs stay short. */
public final class Db {
    private Db() {}
    private static volatile String url, user, pass;
    private static volatile boolean sqlite;

    @FunctionalInterface public interface Binder { void bind(PreparedStatement ps) throws SQLException; }
    @FunctionalInterface public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }
    @FunctionalInterface public interface TxWork { void run(Connection c) throws SQLException; }

    /** Reads db.url/db.user/db.pass, checks connectivity and creates tables if absent. */
    public static void init(Properties p) throws DataAccessException {
        url = p.getProperty("db.url", "jdbc:sqlite:clinic.db");
        user = p.getProperty("db.user", "");
        pass = p.getProperty("db.pass", "");
        sqlite = url.startsWith("jdbc:sqlite");
        try (Connection c = get(); Statement st = c.createStatement()) {
            for (String ddl : loadSchema()) st.executeUpdate(ddl);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to database: " + e.getMessage(), e);
        }
    }
    public static Connection get() throws SQLException {
        return (user == null || user.isEmpty()) ? DriverManager.getConnection(url) : DriverManager.getConnection(url, user, pass);
    }
    public static boolean isSqlite() { return sqlite; }
    public static String describe() { return sqlite ? "SQLite" : "MySQL"; }

    private static List<String> loadSchema() throws DataAccessException {
        String res = sqlite ? "/schema_sqlite.sql" : "/schema_mysql.sql";
        try (InputStream in = Db.class.getResourceAsStream(res)) {
            if (in == null) throw new DataAccessException("Missing " + res);
            String all = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().collect(Collectors.joining("\n"));
            List<String> out = new ArrayList<>();
            for (String s : all.split(";")) if (!s.isBlank()) out.add(s.trim());
            return out;
        } catch (java.io.IOException e) { throw new DataAccessException("Cannot read schema", e); }
    }

    public static <T> List<T> query(String sql, Binder b, RowMapper<T> m) throws DataAccessException {
        List<T> out = new ArrayList<>();
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (b != null) b.bind(ps);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(m.map(rs)); }   // cursor loop
        } catch (SQLException e) { throw new DataAccessException("Query failed", e); }
        return out;
    }
    public static int update(String sql, Binder b) throws DataAccessException {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (b != null) b.bind(ps);
            return ps.executeUpdate();
        } catch (SQLException e) { throw new DataAccessException("Update failed", e); }
    }
    /** INSERT returning the generated key. */
    public static int insert(String sql, Binder b) throws DataAccessException {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            b.bind(ps);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getInt(1) : 0; }
        } catch (SQLException e) { throw new DataAccessException("Insert failed", e); }
    }
    /** Runs several statements atomically: commit on success, rollback on any failure. */
    public static void transaction(TxWork work) throws DataAccessException {
        try (Connection c = get()) {
            c.setAutoCommit(false);
            try { work.run(c); c.commit(); }
            catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        } catch (SQLException e) { throw new DataAccessException(e.getMessage(), e); }
    }

    // ----- null-safe binders / readers -----
    public static void setTs(PreparedStatement ps, int i, java.time.LocalDateTime t) throws SQLException {
        if (t == null) ps.setNull(i, Types.TIMESTAMP); else ps.setTimestamp(i, Timestamp.valueOf(t));
    }
    public static void setDate(PreparedStatement ps, int i, java.time.LocalDate d) throws SQLException {
        if (d == null) ps.setNull(i, Types.DATE); else ps.setDate(i, Date.valueOf(d));
    }
    public static void setInt(PreparedStatement ps, int i, Integer v) throws SQLException {
        if (v == null) ps.setNull(i, Types.INTEGER); else ps.setInt(i, v);
    }
    public static java.time.LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col); return t == null ? null : t.toLocalDateTime();
    }
    public static java.time.LocalDate date(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col); return d == null ? null : d.toLocalDate();
    }
}
