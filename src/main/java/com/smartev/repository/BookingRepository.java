package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Booking;
import com.smartev.model.BookingStatus;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access for the {@code bookings} table (with joins for display). */
@Repository
public class BookingRepository {

    private final DataSource dataSource;

    public BookingRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String BASE_SELECT = """
            SELECT b.booking_id, b.user_id, b.vehicle_id, b.station_id, b.charger_id, b.slot_id,
                   b.booking_date, b.start_time, b.end_time, b.status, b.created_at,
                   s.station_name, ch.charger_number, u.name AS user_name, v.vehicle_number
            FROM bookings b
            LEFT JOIN charging_stations s ON s.station_id = b.station_id
            LEFT JOIN chargers ch         ON ch.charger_id = b.charger_id
            LEFT JOIN users u             ON u.user_id = b.user_id
            LEFT JOIN vehicles v          ON v.vehicle_id = b.vehicle_id
            """;

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setUserId(rs.getInt("user_id"));
        Integer veh = JdbcUtil.getIntOrNull(rs, "vehicle_id");
        b.setVehicleId(veh == null ? 0 : veh);
        b.setStationId(rs.getInt("station_id"));
        b.setChargerId(rs.getInt("charger_id"));
        b.setSlotId(rs.getInt("slot_id"));
        b.setBookingDate(JdbcUtil.getLocalDate(rs, "booking_date"));
        b.setStartTime(JdbcUtil.getLocalTime(rs, "start_time"));
        b.setEndTime(JdbcUtil.getLocalTime(rs, "end_time"));
        b.setStatus(BookingStatus.valueOf(rs.getString("status")));
        b.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        b.setStationName(JdbcUtil.getString(rs, "station_name"));
        b.setChargerNumber(JdbcUtil.getString(rs, "charger_number"));
        b.setUserName(JdbcUtil.getString(rs, "user_name"));
        b.setVehicleNumber(JdbcUtil.getString(rs, "vehicle_number"));
        return b;
    }

    public int save(Booking b) {
        String sql = "INSERT INTO bookings (user_id, vehicle_id, station_id, charger_id, slot_id, booking_date, "
                   + "start_time, end_time, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.getUserId());
            if (b.getVehicleId() > 0) ps.setInt(2, b.getVehicleId()); else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, b.getStationId());
            ps.setInt(4, b.getChargerId());
            ps.setInt(5, b.getSlotId());
            ps.setDate(6, JdbcUtil.toSqlDate(b.getBookingDate()));
            ps.setTime(7, JdbcUtil.toSqlTime(b.getStartTime()));
            ps.setTime(8, JdbcUtil.toSqlTime(b.getEndTime()));
            ps.setString(9, b.getStatus().name());
            ps.setTimestamp(10, JdbcUtil.toSqlTimestamp(b.getCreatedAt()));
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            b.setBookingId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving booking.", e);
        }
    }

    public Optional<Booking> findById(int id) {
        String sql = BASE_SELECT + "WHERE b.booking_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding booking.", e);
        }
        return Optional.empty();
    }

    public List<Booking> findByUser(int userId) {
        String sql = BASE_SELECT + "WHERE b.user_id = ? ORDER BY b.booking_date DESC, b.start_time DESC";
        return query(sql, userId);
    }

    public List<Booking> findAll() {
        String sql = BASE_SELECT + "ORDER BY b.created_at DESC";
        return query(sql, null);
    }

    public List<Booking> findUpcomingByUser(int userId) {
        String sql = BASE_SELECT + "WHERE b.user_id = ? AND b.status IN ('PENDING','CONFIRMED') "
                 + "AND b.booking_date >= ? ORDER BY b.booking_date, b.start_time";
        List<Booking> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, JdbcUtil.toSqlDate(LocalDate.now()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing upcoming bookings.", e);
        }
        return list;
    }

    public List<Booking> findTodays() {
        String sql = BASE_SELECT + "WHERE b.booking_date = ? ORDER BY b.start_time";
        List<Booking> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, JdbcUtil.toSqlDate(LocalDate.now()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing today's bookings.", e);
        }
        return list;
    }

    private List<Booking> query(String sql, Integer param) {
        List<Booking> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing bookings.", e);
        }
        return list;
    }

    public void updateStatus(int bookingId, BookingStatus status) {
        String sql = "UPDATE bookings SET status = ? WHERE booking_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, bookingId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating booking status.", e);
        }
    }

    public int countByUser(int userId) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting bookings.", e);
        }
    }

    public int countUpcomingByUser(int userId) {
        return findUpcomingByUser(userId).size();
    }

    public int countTodays() {
        return findTodays().size();
    }

    public void deleteById(int bookingId) {
        String sql = "DELETE FROM bookings WHERE booking_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting booking.", e);
        }
    }
}
