package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.AuditLog;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC data-access for {@code audit_logs}. */
@Repository
public class AuditLogRepository {

    private final DataSource dataSource;

    public AuditLogRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void log(Integer userId, String action, String details, String ipAddress) {
        String sql = "INSERT INTO audit_logs (user_id, action, details, ip_address, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId);
            else ps.setNull(1, java.sql.Types.INTEGER);
            ps.setString(2, action);
            ps.setString(3, details);
            ps.setString(4, ipAddress);
            ps.setTimestamp(5, JdbcUtil.toSqlTimestamp(java.time.LocalDateTime.now()));
            ps.executeUpdate();
        } catch (SQLException e) {
            // Non-blocking log failure
        }
    }

    public List<AuditLog> findRecent() {
        String sql = "SELECT * FROM audit_logs ORDER BY log_id DESC LIMIT 50";
        List<AuditLog> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AuditLog log = new AuditLog();
                log.setLogId(rs.getInt("log_id"));
                int u = rs.getInt("user_id");
                log.setUserId(rs.wasNull() ? null : u);
                log.setAction(rs.getString("action"));
                log.setDetails(rs.getString("details"));
                log.setIpAddress(rs.getString("ip_address"));
                log.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
                list.add(log);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to fetch audit logs.", e);
        }
        return list;
    }
}
