package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Charger;
import com.smartev.model.ChargerFactory;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargerType;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access for the {@code chargers} table. */
@Repository
public class ChargerRepository {

    private final DataSource dataSource;

    public ChargerRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String BASE_SELECT =
            "SELECT charger_id, station_id, charger_number, charger_type, power_rating, price_per_kwh, status, connector_type FROM chargers ";

    /** Build the correct Charger subclass (ACCharger / DCCharger) from the row. */
    private Charger mapRow(ResultSet rs) throws SQLException {
        ChargerType type = ChargerType.valueOf(rs.getString("charger_type"));
        Charger ch = ChargerFactory.create(type);
        ch.setChargerId(rs.getInt("charger_id"));
        ch.setStationId(rs.getInt("station_id"));
        ch.setChargerNumber(rs.getString("charger_number"));
        ch.setChargerType(type);
        ch.setPowerRating(rs.getDouble("power_rating"));
        ch.setPricePerKwh(rs.getDouble("price_per_kwh"));
        ch.setStatus(ChargerStatus.valueOf(rs.getString("status")));
        ch.setConnectorType(rs.getString("connector_type"));
        return ch;
    }

    public List<Charger> findByStation(int stationId) {
        String sql = BASE_SELECT + "WHERE station_id = ? ORDER BY charger_number";
        List<Charger> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing chargers.", e);
        }
        return list;
    }

    public List<Charger> findAll() {
        String sql = BASE_SELECT + "ORDER BY station_id, charger_number";
        List<Charger> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing chargers.", e);
        }
        return list;
    }

    public Optional<Charger> findById(int id) {
        String sql = BASE_SELECT + "WHERE charger_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding charger.", e);
        }
        return Optional.empty();
    }

    public int save(Charger ch) {
        String sql = "INSERT INTO chargers (station_id, charger_number, charger_type, power_rating, price_per_kwh, status, connector_type) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ch.getStationId());
            ps.setString(2, ch.getChargerNumber());
            ps.setString(3, ch.getChargerType().name());
            ps.setDouble(4, ch.getPowerRating());
            ps.setDouble(5, ch.getPricePerKwh());
            ps.setString(6, ch.getStatus().name());
            ps.setString(7, ch.getConnectorType() != null ? ch.getConnectorType() : "CCS-2");
            ps.executeUpdate();
            int id = com.smartev.util.JdbcUtil.getGeneratedKey(ps);
            ch.setChargerId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving charger.", e);
        }
    }

    public void update(Charger ch) {
        String sql = "UPDATE chargers SET station_id=?, charger_number=?, charger_type=?, power_rating=?, price_per_kwh=?, status=?, connector_type=? "
                   + "WHERE charger_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ch.getStationId());
            ps.setString(2, ch.getChargerNumber());
            ps.setString(3, ch.getChargerType().name());
            ps.setDouble(4, ch.getPowerRating());
            ps.setDouble(5, ch.getPricePerKwh());
            ps.setString(6, ch.getStatus().name());
            ps.setString(7, ch.getConnectorType() != null ? ch.getConnectorType() : "CCS-2");
            ps.setInt(8, ch.getChargerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating charger.", e);
        }
    }

    public void updateStatus(int chargerId, ChargerStatus status) {
        String sql = "UPDATE chargers SET status = ? WHERE charger_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, chargerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating charger status.", e);
        }
    }

    public void deleteById(int chargerId) {
        String sql = "DELETE FROM chargers WHERE charger_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, chargerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting charger.", e);
        }
    }

    public int countByStatus(ChargerStatus status) {
        String sql = "SELECT COUNT(*) FROM chargers WHERE status = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting chargers.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM chargers";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting chargers.", e);
        }
    }
}
