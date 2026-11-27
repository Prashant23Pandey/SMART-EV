package com.smartev.repository;

import com.smartev.exception.DatabaseException;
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

/** JDBC data-access for {@code favourite_stations}. */
@Repository
public class FavouriteRepository {

    private final DataSource dataSource;

    public FavouriteRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Integer> findStationIdsByUser(int userId) {
        String sql = "SELECT station_id FROM favourite_stations WHERE user_id = ? ORDER BY created_at DESC";
        List<Integer> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to fetch favourite stations.", e);
        }
        return list;
    }

    public boolean isFavourite(int userId, int stationId) {
        String sql = "SELECT COUNT(*) FROM favourite_stations WHERE user_id = ? AND station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to check favourite status.", e);
        }
    }

    public void add(int userId, int stationId) {
        String sql = "MERGE INTO favourite_stations (user_id, station_id, created_at) KEY (user_id, station_id) VALUES (?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, stationId);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        } catch (SQLException e) {
            // fallback if MERGE not supported on MySQL
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT IGNORE INTO favourite_stations (user_id, station_id, created_at) VALUES (?, ?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, stationId);
                ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new DatabaseException("Unable to add favourite station.", ex);
            }
        }
    }

    public void remove(int userId, int stationId) {
        String sql = "DELETE FROM favourite_stations WHERE user_id = ? AND station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, stationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to remove favourite station.", e);
        }
    }
}
