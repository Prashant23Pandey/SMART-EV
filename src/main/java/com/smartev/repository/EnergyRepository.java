package com.smartev.repository;

import com.smartev.dto.EnergySummary;
import com.smartev.exception.DatabaseException;
import com.smartev.model.EnergyRecord;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC data-access + aggregation for the {@code energy_records} table. */
@Repository
public class EnergyRepository {

    private final DataSource dataSource;

    public EnergyRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int save(EnergyRecord r) {
        String sql = "INSERT INTO energy_records (session_id, charger_id, station_id, energy_consumed, "
                   + "duration_minutes, cost, recorded_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getSessionId());
            ps.setInt(2, r.getChargerId());
            ps.setInt(3, r.getStationId());
            ps.setDouble(4, r.getEnergyConsumed());
            ps.setDouble(5, r.getDurationMinutes());
            ps.setDouble(6, r.getCost());
            ps.setTimestamp(7, JdbcUtil.toSqlTimestamp(r.getRecordedAt()));
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            r.setRecordId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving energy record.", e);
        }
    }

    public List<EnergyRecord> findAll() {
        String sql = """
                SELECT e.*, s.station_name, ch.charger_number
                FROM energy_records e
                LEFT JOIN charging_stations s ON s.station_id = e.station_id
                LEFT JOIN chargers ch ON ch.charger_id = e.charger_id
                ORDER BY e.recorded_at DESC
                """;
        List<EnergyRecord> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                EnergyRecord r = new EnergyRecord();
                r.setRecordId(rs.getInt("record_id"));
                r.setSessionId(rs.getInt("session_id"));
                r.setChargerId(rs.getInt("charger_id"));
                r.setStationId(rs.getInt("station_id"));
                r.setEnergyConsumed(rs.getDouble("energy_consumed"));
                r.setDurationMinutes(rs.getDouble("duration_minutes"));
                r.setCost(rs.getDouble("cost"));
                r.setRecordedAt(JdbcUtil.getLocalDateTime(rs, "recorded_at"));
                r.setStationName(JdbcUtil.getString(rs, "station_name"));
                r.setChargerNumber(JdbcUtil.getString(rs, "charger_number"));
                list.add(r);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing energy records.", e);
        }
        return list;
    }

    /** Total energy (kWh) recorded within the last N days (0 = today only). */
    public double sumEnergySinceDays(int days) {
        String sql = "SELECT COALESCE(SUM(energy_consumed),0) FROM energy_records "
                   + "WHERE recorded_at >= DATEADD('DAY', ?, CURRENT_TIMESTAMP)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, -days);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getDouble(1); }
        } catch (SQLException e) {
            // DATEADD is H2/SQL-Server syntax; fall back for MySQL compatibility.
            return sumEnergySinceDaysPortable(days);
        }
    }

    private double sumEnergySinceDaysPortable(int days) {
        String sql = "SELECT COALESCE(SUM(energy_consumed),0) FROM energy_records "
                   + "WHERE recorded_at >= ?";
        java.sql.Timestamp since = java.sql.Timestamp.valueOf(
                java.time.LocalDateTime.now().minusDays(days));
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, since);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getDouble(1); }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to sum energy consumption.", e);
        }
    }

    public double sumEnergyByUser(int userId) {
        String sql = "SELECT COALESCE(SUM(cs.energy_consumed),0) FROM charging_sessions cs WHERE cs.user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getDouble(1); }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to sum user energy.", e);
        }
    }

    public double sumCostByUser(int userId) {
        String sql = "SELECT COALESCE(SUM(cs.total_cost),0) FROM charging_sessions cs WHERE cs.user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getDouble(1); }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to sum user cost.", e);
        }
    }

    /** Energy grouped by station (used for the bar chart + utilization insights). */
    public List<EnergySummary> sumByStation() {
        String sql = """
                SELECT s.station_name AS label,
                       COALESCE(SUM(e.energy_consumed),0) AS energy,
                       COALESCE(SUM(e.cost),0) AS revenue,
                       COUNT(e.record_id) AS sessions
                FROM charging_stations s
                LEFT JOIN energy_records e ON e.station_id = s.station_id
                GROUP BY s.station_id, s.station_name
                ORDER BY energy DESC
                """;
        return summaries(sql);
    }

    /** Energy grouped by charger (find heavily-used chargers). */
    public List<EnergySummary> sumByCharger() {
        String sql = """
                SELECT ch.charger_number AS label,
                       COALESCE(SUM(e.energy_consumed),0) AS energy,
                       COALESCE(SUM(e.cost),0) AS revenue,
                       COUNT(e.record_id) AS sessions
                FROM chargers ch
                LEFT JOIN energy_records e ON e.charger_id = ch.charger_id
                GROUP BY ch.charger_id, ch.charger_number
                ORDER BY energy DESC
                """;
        return summaries(sql);
    }

    /** Energy grouped by hour-of-day (find peak usage periods). */
    public List<EnergySummary> sumByHour() {
        String sql = """
                SELECT CAST(HOUR(recorded_at) AS VARCHAR) AS label,
                       COALESCE(SUM(energy_consumed),0) AS energy,
                       COALESCE(SUM(cost),0) AS revenue,
                       COUNT(record_id) AS sessions
                FROM energy_records
                GROUP BY HOUR(recorded_at)
                ORDER BY HOUR(recorded_at)
                """;
        return summaries(sql);
    }

    private List<EnergySummary> summaries(String sql) {
        List<EnergySummary> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new EnergySummary(
                        JdbcUtil.getString(rs, "label"),
                        rs.getDouble("energy"),
                        rs.getDouble("revenue"),
                        rs.getInt("sessions")));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to aggregate energy data.", e);
        }
        return list;
    }
}
