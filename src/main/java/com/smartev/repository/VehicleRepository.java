package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Vehicle;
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

/** JDBC data-access for the {@code vehicles} table. */
@Repository
public class VehicleRepository {

    private final DataSource dataSource;

    public VehicleRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private Vehicle mapRow(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setVehicleId(rs.getInt("vehicle_id"));
        v.setUserId(rs.getInt("user_id"));
        v.setVehicleNumber(rs.getString("vehicle_number"));
        v.setVehicleModel(JdbcUtil.getString(rs, "vehicle_model"));
        v.setBatteryCapacity(rs.getDouble("battery_capacity"));
        v.setVehicleType(JdbcUtil.getString(rs, "vehicle_type"));
        v.setConnectorType(JdbcUtil.getString(rs, "connector_type") != null ? rs.getString("connector_type") : "CCS-2");
        v.setCurrentBatteryPct(rs.getDouble("current_battery_pct") > 0 ? rs.getDouble("current_battery_pct") : 75.0);
        v.setAvgConsumption(rs.getDouble("avg_consumption") > 0 ? rs.getDouble("avg_consumption") : 15.0);
        return v;
    }

    public List<Vehicle> findByUser(int userId) {
        String sql = "SELECT * FROM vehicles WHERE user_id = ? ORDER BY vehicle_id";
        List<Vehicle> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing vehicles.", e);
        }
        return list;
    }

    public Optional<Vehicle> findById(int id) {
        String sql = "SELECT * FROM vehicles WHERE vehicle_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding vehicle.", e);
        }
        return Optional.empty();
    }

    public int save(Vehicle v) {
        String sql = "INSERT INTO vehicles (user_id, vehicle_number, vehicle_model, battery_capacity, vehicle_type, connector_type, current_battery_pct, avg_consumption) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, v.getUserId());
            ps.setString(2, v.getVehicleNumber());
            ps.setString(3, v.getVehicleModel());
            ps.setDouble(4, v.getBatteryCapacity());
            ps.setString(5, v.getVehicleType());
            ps.setString(6, v.getConnectorType() != null ? v.getConnectorType() : "CCS-2");
            ps.setDouble(7, v.getCurrentBatteryPct() > 0 ? v.getCurrentBatteryPct() : 75.0);
            ps.setDouble(8, v.getAvgConsumption() > 0 ? v.getAvgConsumption() : 15.0);
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            v.setVehicleId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving vehicle.", e);
        }
    }

    public void update(Vehicle v) {
        String sql = "UPDATE vehicles SET vehicle_number=?, vehicle_model=?, battery_capacity=?, vehicle_type=?, connector_type=?, current_battery_pct=?, avg_consumption=? "
                   + "WHERE vehicle_id=? AND user_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, v.getVehicleNumber());
            ps.setString(2, v.getVehicleModel());
            ps.setDouble(3, v.getBatteryCapacity());
            ps.setString(4, v.getVehicleType());
            ps.setString(5, v.getConnectorType() != null ? v.getConnectorType() : "CCS-2");
            ps.setDouble(6, v.getCurrentBatteryPct());
            ps.setDouble(7, v.getAvgConsumption());
            ps.setInt(8, v.getVehicleId());
            ps.setInt(9, v.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating vehicle.", e);
        }
    }

    public void delete(int userId, int vehicleId) {
        String sql = "DELETE FROM vehicles WHERE vehicle_id=? AND user_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, vehicleId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting vehicle.", e);
        }
    }

    public void deleteById(int vehicleId, int userId) {
        delete(userId, vehicleId);
    }
}
