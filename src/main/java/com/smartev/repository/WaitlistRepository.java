package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.WaitlistEntry;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC data-access for the {@code waitlist} table. */
@Repository
public class WaitlistRepository {

    private final DataSource dataSource;

    public WaitlistRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private WaitlistEntry mapRow(ResultSet rs) throws SQLException {
        WaitlistEntry w = new WaitlistEntry();
        w.setWaitlistId(rs.getInt("waitlist_id"));
        w.setStationId(rs.getInt("station_id"));
        w.setUserId(rs.getInt("user_id"));
        int vehId = rs.getInt("vehicle_id");
        w.setVehicleId(rs.wasNull() ? null : vehId);
        w.setQueuePosition(rs.getInt("queue_position"));
        w.setStatus(rs.getString("status"));
        w.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        try {
            w.setStationName(rs.getString("station_name"));
        } catch (SQLException ignored) {}
        return w;
    }

    public List<WaitlistEntry> findByUser(int userId) {
        String sql = """
                SELECT w.*, s.station_name
                FROM waitlist w
                JOIN charging_stations s ON w.station_id = s.station_id
                WHERE w.user_id = ? AND w.status = 'WAITING'
                ORDER BY w.waitlist_id DESC
                """;
        List<WaitlistEntry> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to fetch user waitlist.", e);
        }
        return list;
    }

    public int nextPosition(int stationId) {
        String sql = "SELECT COALESCE(MAX(queue_position), 0) + 1 FROM waitlist WHERE station_id = ? AND status = 'WAITING'";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to calculate queue position.", e);
        }
    }

    public int save(WaitlistEntry w) {
        String sql = "INSERT INTO waitlist (station_id, user_id, vehicle_id, queue_position, status, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, w.getStationId());
            ps.setInt(2, w.getUserId());
            if (w.getVehicleId() != null) ps.setInt(3, w.getVehicleId());
            else ps.setNull(3, java.sql.Types.INTEGER);
            ps.setInt(4, w.getQueuePosition());
            ps.setString(5, w.getStatus());
            ps.setTimestamp(6, JdbcUtil.toSqlTimestamp(w.getCreatedAt()));
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            w.setWaitlistId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to join waitlist.", e);
        }
    }

    public void updateStatus(int waitlistId, String status) {
        String sql = "UPDATE waitlist SET status = ? WHERE waitlist_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, waitlistId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to update waitlist status.", e);
        }
    }
}
