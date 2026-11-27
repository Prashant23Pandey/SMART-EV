package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Review;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC data-access for the {@code reviews} table. */
@Repository
public class ReviewRepository {

    private final DataSource dataSource;

    public ReviewRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setReviewId(rs.getInt("review_id"));
        r.setStationId(rs.getInt("station_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setUserName(rs.getString("user_name"));
        r.setRating(rs.getInt("rating"));
        r.setComment(JdbcUtil.getString(rs, "comment"));
        r.setStatus(rs.getString("status"));
        r.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        return r;
    }

    public List<Review> findByStation(int stationId) {
        String sql = "SELECT * FROM reviews WHERE station_id = ? AND status = 'APPROVED' ORDER BY review_id DESC";
        List<Review> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list reviews for station.", e);
        }
        return list;
    }

    public List<Review> findAll() {
        String sql = "SELECT * FROM reviews ORDER BY review_id DESC";
        List<Review> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list all reviews.", e);
        }
        return list;
    }

    public int save(Review r) {
        String sql = "INSERT INTO reviews (station_id, user_id, user_name, rating, comment, status, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getStationId());
            ps.setInt(2, r.getUserId());
            ps.setString(3, r.getUserName());
            ps.setInt(4, r.getRating());
            ps.setString(5, r.getComment());
            ps.setString(6, r.getStatus());
            ps.setTimestamp(7, JdbcUtil.toSqlTimestamp(r.getCreatedAt()));
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            r.setReviewId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to save review.", e);
        }
    }

    public void updateStatus(int reviewId, String status) {
        String sql = "UPDATE reviews SET status = ? WHERE review_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, reviewId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to update review status.", e);
        }
    }
}
