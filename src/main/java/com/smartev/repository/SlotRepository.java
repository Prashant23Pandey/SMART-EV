package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.ChargingSlot;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access for the {@code charging_slots} table. */
@Repository
public class SlotRepository {

    private final DataSource dataSource;

    public SlotRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private ChargingSlot mapRow(ResultSet rs) throws SQLException {
        ChargingSlot s = new ChargingSlot();
        s.setSlotId(rs.getInt("slot_id"));
        s.setChargerId(rs.getInt("charger_id"));
        s.setStationId(rs.getInt("station_id"));
        s.setSlotDate(JdbcUtil.getLocalDate(rs, "slot_date"));
        s.setStartTime(JdbcUtil.getLocalTime(rs, "start_time"));
        s.setEndTime(JdbcUtil.getLocalTime(rs, "end_time"));
        s.setBooked(rs.getBoolean("booked"));
        return s;
    }

    /** All slots for a charger on a given date, ordered by start time. */
    public List<ChargingSlot> findByChargerAndDate(int chargerId, LocalDate date) {
        String sql = "SELECT * FROM charging_slots WHERE charger_id = ? AND slot_date = ? ORDER BY start_time";
        List<ChargingSlot> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, chargerId);
            ps.setDate(2, JdbcUtil.toSqlDate(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing slots.", e);
        }
        return list;
    }

    /**
     * Detects an overlapping, still-booked slot for the same charger.
     * Overlap test: existing.start < new.end AND existing.end > new.start.
     * This is the core rule that prevents double-booking.
     */
    public boolean existsConflicting(int chargerId, LocalDate date, LocalTime start, LocalTime end) {
        String sql = "SELECT COUNT(*) FROM charging_slots WHERE charger_id = ? AND slot_date = ? AND booked = TRUE "
                   + "AND start_time < ? AND end_time > ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, chargerId);
            ps.setDate(2, JdbcUtil.toSqlDate(date));
            ps.setTime(3, JdbcUtil.toSqlTime(end));
            ps.setTime(4, JdbcUtil.toSqlTime(start));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while checking slot conflict.", e);
        }
    }

    /**
     * Checks if there is an active booking (CONFIRMED or PENDING) overlapping this interval on the charger.
     */
    public boolean existsOverlappingBooking(int chargerId, LocalDate date, LocalTime start, LocalTime end) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE charger_id = ? AND booking_date = ? "
                   + "AND status IN ('PENDING', 'CONFIRMED') AND start_time < ? AND end_time > ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, chargerId);
            ps.setDate(2, JdbcUtil.toSqlDate(date));
            ps.setTime(3, JdbcUtil.toSqlTime(end));
            ps.setTime(4, JdbcUtil.toSqlTime(start));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while checking overlapping booking.", e);
        }
    }

    /**
     * Atomically claims a slot if it is not already booked.
     * Prevents race conditions and double-booking.
     * Returns true if claimed, false if already booked.
     */
    public boolean claimSlot(int slotId) {
        String sql = "UPDATE charging_slots SET booked = TRUE WHERE slot_id = ? AND booked = FALSE";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            int updated = ps.executeUpdate();
            return updated > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while claiming slot.", e);
        }
    }

    public Optional<ChargingSlot> findById(int slotId) {
        String sql = "SELECT * FROM charging_slots WHERE slot_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding slot.", e);
        }
        return Optional.empty();
    }

    /** Find (or lazily create) a slot matching charger/date/time. */
    public Optional<ChargingSlot> findOrCreate(int chargerId, int stationId, LocalDate date,
                                               LocalTime start, LocalTime end) {
        String find = "SELECT * FROM charging_slots WHERE charger_id = ? AND slot_date = ? AND start_time = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(find)) {
            ps.setInt(1, chargerId);
            ps.setDate(2, JdbcUtil.toSqlDate(date));
            ps.setTime(3, JdbcUtil.toSqlTime(start));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding slot.", e);
        }
        ChargingSlot created = save(new ChargingSlot(chargerId, stationId, date, start, end));
        return Optional.of(created);
    }

    public ChargingSlot save(ChargingSlot s) {
        String sql = "INSERT INTO charging_slots (charger_id, station_id, slot_date, start_time, end_time, booked) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getChargerId());
            ps.setInt(2, s.getStationId());
            ps.setDate(3, JdbcUtil.toSqlDate(s.getSlotDate()));
            ps.setTime(4, JdbcUtil.toSqlTime(s.getStartTime()));
            ps.setTime(5, JdbcUtil.toSqlTime(s.getEndTime()));
            ps.setBoolean(6, s.isBooked());
            ps.executeUpdate();
            s.setSlotId(JdbcUtil.getGeneratedKey(ps));
            return s;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving slot.", e);
        }
    }

    public void setBooked(int slotId, boolean booked) {
        String sql = "UPDATE charging_slots SET booked = ? WHERE slot_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, booked);
            ps.setInt(2, slotId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating slot.", e);
        }
    }

    public List<ChargingSlot> findByStationAndDate(int stationId, LocalDate date) {
        String sql = "SELECT * FROM charging_slots WHERE station_id = ? AND slot_date = ? ORDER BY charger_id, start_time";
        List<ChargingSlot> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            ps.setDate(2, JdbcUtil.toSqlDate(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing station slots.", e);
        }
        return list;
    }

    public void deleteById(int slotId) {
        String sql = "DELETE FROM charging_slots WHERE slot_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting slot.", e);
        }
    }
}
