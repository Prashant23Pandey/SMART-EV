package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.StationSyncLog;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class StationSyncLogRepository {

    private final DataSource dataSource;

    public StationSyncLogRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int save(StationSyncLog log) {
        String sql = "INSERT INTO station_sync_logs (sync_source, status, records_fetched, records_imported, duplicates_skipped, details, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, log.getSyncSource());
            ps.setString(2, log.getStatus());
            ps.setInt(3, log.getRecordsFetched());
            ps.setInt(4, log.getRecordsImported());
            ps.setInt(5, log.getDuplicatesSkipped());
            ps.setString(6, log.getDetails());
            ps.setTimestamp(7, Timestamp.valueOf(log.getCreatedAt() != null ? log.getCreatedAt() : LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    log.setLogId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to save station sync log.", e);
        }
    }

    public List<StationSyncLog> findRecent(int limit) {
        String sql = "SELECT log_id, sync_source, status, records_fetched, records_imported, duplicates_skipped, details, created_at "
                   + "FROM station_sync_logs ORDER BY log_id DESC LIMIT ?";
        List<StationSyncLog> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StationSyncLog l = new StationSyncLog();
                    l.setLogId(rs.getInt("log_id"));
                    l.setSyncSource(rs.getString("sync_source"));
                    l.setStatus(rs.getString("status"));
                    l.setRecordsFetched(rs.getInt("records_fetched"));
                    l.setRecordsImported(rs.getInt("records_imported"));
                    l.setDuplicatesSkipped(rs.getInt("duplicates_skipped"));
                    l.setDetails(rs.getString("details"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    l.setCreatedAt(ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
                    list.add(l);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list station sync logs.", e);
        }
        return list;
    }
}
