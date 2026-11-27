package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Role;
import com.smartev.model.User;
import com.smartev.model.UserFactory;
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

/**
 * Data-access object for the {@code users} table.
 *
 * JDBC demonstration (academic requirement):
 *   Connection      -> obtained from the injected DataSource (pooled)
 *   PreparedStatement -> parameterised SQL, which prevents SQL injection
 *   ResultSet        -> rows mapped into User objects via a factory
 *   try-with-resources -> connections/statements auto-close; SQLException is
 *                         translated into our custom DatabaseException.
 */
@Repository
public class UserRepository {

    private final DataSource dataSource;

    // Constructor injection (Spring wires the DataSource bean for us)
    public UserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String BASE_SELECT =
            "SELECT user_id, name, email, password, phone, role, registration_date FROM users ";

    /** Map the current ResultSet row into the correct User subclass (polymorphism). */
    private User mapRow(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        User user = UserFactory.create(role);       // Admin or EVUser
        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setPhone(JdbcUtil.getString(rs, "phone"));
        user.setRole(role);
        user.setRegistrationDate(JdbcUtil.getLocalDateTime(rs, "registration_date"));
        return user;
    }

    public Optional<User> findByEmail(String email) {
        String sql = BASE_SELECT + "WHERE email = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding user by email.", e);
        }
        return Optional.empty();
    }

    public Optional<User> findById(int userId) {
        String sql = BASE_SELECT + "WHERE user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding user by id.", e);
        }
        return Optional.empty();
    }

    public List<User> findAll() {
        String sql = BASE_SELECT + "ORDER BY user_id";
        List<User> users = new ArrayList<>();       // Collections: ArrayList + List
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing users.", e);
        }
        return users;
    }

    public boolean emailExists(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while checking email.", e);
        }
    }

    /** INSERT a new user and set the generated id on the object. */
    public int save(User user) {
        String sql = "INSERT INTO users (name, email, password, phone, role, registration_date) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getRole().name());
            ps.setTimestamp(6, JdbcUtil.toSqlTimestamp(user.getRegistrationDate()));
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            user.setUserId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving user.", e);
        }
    }

    public void update(User user) {
        String sql = "UPDATE users SET name = ?, phone = ?, password = ? WHERE user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getPhone());
            ps.setString(3, user.getPassword());
            ps.setInt(4, user.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating user.", e);
        }
    }

    public void deleteById(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting user.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'USER'";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting users.", e);
        }
    }
}
