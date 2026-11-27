package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.ChargingSession;
import com.smartev.model.SessionStatus;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access for the {@code charging_sessions} table. */
@Repository
public class SessionRepository {

    private final DataSource dataSource;

    public SessionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String BASE_SELECT = """
            SELECT cs.session_id, cs.booking_id, cs.user_id, cs.charger_id, cs.start_time, cs.end_time,
                   cs.energy_consumed, cs.charging_duration, cs.total_cost, cs.session_status,
                   s.station_name, ch.charger_number, ch.price_per_kwh, u.name AS user_name
            FROM charging_sessions cs
            LEFT JOIN bookings b        ON b.booking_id = cs.booking_id
            LEFT JOIN charging_stations s ON s.station_id = b.station_id
            LEFT JOIN chargers ch       ON ch.charger_id = cs.charger_id
            LEFT JOIN users u           ON u.user_id = cs.user_id
            """;

    private ChargingSession mapRow(ResultSet rs) throws SQLException {
        ChargingSession s = new ChargingSession();
        s.setSessionId(rs.getInt("session_id"));
        s.setBookingId(rs.getInt("booking_id"));
        s.setUserId(rs.getInt("user_id"));
        s.setChargerId(rs.getInt("charger_id"));
        s.setStartTime(JdbcUtil.getLocalDateTime(rs, "start_time"));
        s.setEndTime(JdbcUtil.getLocalDateTime(rs, "end_time"));
        s.setEnergyConsumed(rs.getDouble("energy_consumed"));
        s.setChargingDuration(rs.getDouble("charging_duration"));
        s.setTotalCost(rs.getDouble("total_cost"));
        s.setSessionStatus(SessionStatus.valueOf(rs.getString("session_status")));
        s.setStationName(JdbcUtil.getString(rs, "station_name"));
        s.setChargerNumber(JdbcUtil.getString(rs, "charger_number"));
        s.setUserName(JdbcUtil.getString(rs, "user_name"));
        s.setPricePerKwh(rs.getDouble("price_per_kwh"));
        return s;
    }

    public int save(ChargingSession s) {
        String sql = "INSERT INTO charging_sessions (booking_id, user_id, charger_id, start_time, end_time, "
                   + "energy_consumed, charging_duration, total_cost, session_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getBookingId());
            ps.setInt(2, s.getUserId());
            ps.setInt(3, s.getChargerId());
            ps.setTimestamp(4, JdbcUtil.toSqlTimestamp(s.getStartTime()));
            ps.setTimestamp(5, JdbcUtil.toSqlTimestamp(s.getEndTime()));
            ps.setDouble(6, s.getEnergyConsumed());
            ps.setDouble(7, s.getChargingDuration());
            ps.setDouble(8, s.getTotalCost());
            ps.setString(9, s.getSessionStatus().name());
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            s.setSessionId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving session.", e);
        }
    }

    public void update(ChargingSession s) {
        String sql = "UPDATE charging_sessions SET start_time=?, end_time=?, energy_consumed=?, charging_duration=?, "
                   + "total_cost=?, session_status=? WHERE session_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, JdbcUtil.toSqlTimestamp(s.getStartTime()));
            ps.setTimestamp(2, JdbcUtil.toSqlTimestamp(s.getEndTime()));
            ps.setDouble(3, s.getEnergyConsumed());
            ps.setDouble(4, s.getChargingDuration());
            ps.setDouble(5, s.getTotalCost());
            ps.setString(6, s.getSessionStatus().name());
            ps.setInt(7, s.getSessionId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating session.", e);
        }
    }

    public Optional<ChargingSession> findById(int id) {
        String sql = BASE_SELECT + "WHERE cs.session_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding session.", e);
        }
        return Optional.empty();
    }

    public Optional<ChargingSession> findByBooking(int bookingId) {
        String sql = BASE_SELECT + "WHERE cs.booking_id = ? ORDER BY cs.session_id DESC";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding session by booking.", e);
        }
        return Optional.empty();
    }

    public Optional<ChargingSession> findActiveByUser(int userId) {
        String sql = BASE_SELECT + "WHERE cs.user_id = ? AND cs.session_status = 'ACTIVE' ORDER BY cs.session_id DESC";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding active session.", e);
        }
        return Optional.empty();
    }

    public List<ChargingSession> findByUser(int userId) {
        String sql = BASE_SELECT + "WHERE cs.user_id = ? ORDER BY cs.session_id DESC";
        return query(sql, userId);
    }

    public List<ChargingSession> findAll() {
        return query(BASE_SELECT + "ORDER BY cs.session_id DESC", null);
    }

    public List<ChargingSession> findByStatus(SessionStatus status) {
        String sql = BASE_SELECT + "WHERE cs.session_status = ? ORDER BY cs.session_id DESC";
        List<ChargingSession> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing sessions by status.", e);
        }
        return list;
    }

    private List<ChargingSession> query(String sql, Integer param) {
        List<ChargingSession> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing sessions.", e);
        }
        return list;
    }

    public int countActive() {
        String sql = "SELECT COUNT(*) FROM charging_sessions WHERE session_status = 'ACTIVE'";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting active sessions.", e);
        }
    }

    public int countActiveByUser(int userId) {
        String sql = "SELECT COUNT(*) FROM charging_sessions WHERE session_status = 'ACTIVE' AND user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting user sessions.", e);
        }
    }
}
