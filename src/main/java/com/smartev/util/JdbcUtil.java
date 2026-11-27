package com.smartev.util;

import com.smartev.exception.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Small JDBC helpers shared by all repositories.
 *
 * These methods demonstrate the core JDBC objects (Connection, PreparedStatement,
 * ResultSet) and centralise SQLException -> DatabaseException translation so the
 * rest of the app deals with our own custom exception instead of raw SQL errors.
 */
public final class JdbcUtil {

    private JdbcUtil() {
    }

    /** Return the auto-generated primary key after an INSERT. */
    public static int getGeneratedKey(PreparedStatement ps) {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
            throw new DatabaseException("Insert succeeded but no generated key was returned.");
        } catch (SQLException e) {
            throw new DatabaseException("Unable to read generated key.", e);
        }
    }

    // ---- Null-safe ResultSet readers --------------------------------------

    public static String getString(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return rs.wasNull() ? null : v;
    }

    public static Integer getIntOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    public static Double getDoubleOrNull(ResultSet rs, String col) throws SQLException {
        double v = rs.getDouble(col);
        return rs.wasNull() ? null : v;
    }

    public static LocalDate getLocalDate(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    public static LocalTime getLocalTime(ResultSet rs, String col) throws SQLException {
        java.sql.Time t = rs.getTime(col);
        return t == null ? null : t.toLocalTime();
    }

    public static LocalDateTime getLocalDateTime(ResultSet rs, String col) throws SQLException {
        java.sql.Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toLocalDateTime();
    }

    // ---- java.time -> JDBC type conversions -------------------------------

    public static java.sql.Date toSqlDate(LocalDate d) {
        return d == null ? null : java.sql.Date.valueOf(d);
    }

    public static java.sql.Time toSqlTime(LocalTime t) {
        return t == null ? null : java.sql.Time.valueOf(t);
    }

    public static java.sql.Timestamp toSqlTimestamp(LocalDateTime dt) {
        return dt == null ? null : java.sql.Timestamp.valueOf(dt);
    }

    /** Close a Connection quietly (used in finally blocks). */
    public static void closeQuietly(Connection c) {
        if (c != null) {
            try { c.close(); } catch (SQLException ignored) { }
        }
    }

    /** Close a Statement quietly. */
    public static void closeQuietly(Statement s) {
        if (s != null) {
            try { s.close(); } catch (SQLException ignored) { }
        }
    }
}
