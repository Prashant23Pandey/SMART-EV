package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.ChargingStation;
import com.smartev.model.StationStatus;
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

/** JDBC data-access for the {@code charging_stations} table. */
@Repository
public class StationRepository {

    private final DataSource dataSource;

    public StationRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * availableChargers is derived by counting chargers with status AVAILABLE,
     * so it never drifts out of sync with the chargers table.
     */
    private static final String BASE_SELECT = """
            SELECT s.station_id, s.station_name, s.location, s.address, s.contact_number,
                   s.opening_time, s.closing_time, s.total_chargers, s.status,
                   s.latitude, s.longitude, s.rating, s.facilities, s.pricing_notes,
                   (SELECT COUNT(*) FROM chargers ch
                      WHERE ch.station_id = s.station_id AND ch.status = 'AVAILABLE') AS available_chargers
            FROM charging_stations s
            """;

    private ChargingStation mapRow(ResultSet rs) throws SQLException {
        ChargingStation st = new ChargingStation();
        st.setStationId(rs.getInt("station_id"));
        st.setStationName(rs.getString("station_name"));
        st.setLocation(JdbcUtil.getString(rs, "location"));
        st.setAddress(JdbcUtil.getString(rs, "address"));
        st.setContactNumber(JdbcUtil.getString(rs, "contact_number"));
        st.setOpeningTime(JdbcUtil.getLocalTime(rs, "opening_time"));
        st.setClosingTime(JdbcUtil.getLocalTime(rs, "closing_time"));
        st.setTotalChargers(rs.getInt("total_chargers"));
        st.setAvailableChargers(rs.getInt("available_chargers"));
        st.setStatus(StationStatus.valueOf(rs.getString("status")));
        st.setLatitude(rs.getDouble("latitude"));
        st.setLongitude(rs.getDouble("longitude"));
        st.setRating(rs.getDouble("rating"));
        st.setFacilities(JdbcUtil.getString(rs, "facilities"));
        st.setPricingNotes(JdbcUtil.getString(rs, "pricing_notes"));
        return st;
    }

    public List<ChargingStation> findAll() {
        String sql = BASE_SELECT + "ORDER BY s.station_id";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing stations.", e);
        }
        return list;
    }

    public Optional<ChargingStation> findById(int id) {
        String sql = BASE_SELECT + "WHERE s.station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding station.", e);
        }
        return Optional.empty();
    }

    public int save(ChargingStation st) {
        String sql = "INSERT INTO charging_stations (station_name, location, address, contact_number, "
                   + "opening_time, closing_time, total_chargers, status, latitude, longitude, rating, facilities, pricing_notes) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, st.getStationName());
            ps.setString(2, st.getLocation());
            ps.setString(3, st.getAddress());
            ps.setString(4, st.getContactNumber());
            ps.setTime(5, JdbcUtil.toSqlTime(st.getOpeningTime()));
            ps.setTime(6, JdbcUtil.toSqlTime(st.getClosingTime()));
            ps.setInt(7, st.getTotalChargers());
            ps.setString(8, st.getStatus().name());
            ps.setDouble(9, st.getLatitude());
            ps.setDouble(10, st.getLongitude());
            ps.setDouble(11, st.getRating());
            ps.setString(12, st.getFacilities());
            ps.setString(13, st.getPricingNotes());
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            st.setStationId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving station.", e);
        }
    }

    public void update(ChargingStation st) {
        String sql = "UPDATE charging_stations SET station_name=?, location=?, address=?, contact_number=?, "
                   + "opening_time=?, closing_time=?, total_chargers=?, status=?, latitude=?, longitude=?, rating=?, facilities=?, pricing_notes=? "
                   + "WHERE station_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, st.getStationName());
            ps.setString(2, st.getLocation());
            ps.setString(3, st.getAddress());
            ps.setString(4, st.getContactNumber());
            ps.setTime(5, JdbcUtil.toSqlTime(st.getOpeningTime()));
            ps.setTime(6, JdbcUtil.toSqlTime(st.getClosingTime()));
            ps.setInt(7, st.getTotalChargers());
            ps.setString(8, st.getStatus().name());
            ps.setDouble(9, st.getLatitude());
            ps.setDouble(10, st.getLongitude());
            ps.setDouble(11, st.getRating());
            ps.setString(12, st.getFacilities());
            ps.setString(13, st.getPricingNotes());
            ps.setInt(14, st.getStationId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating station.", e);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM charging_stations WHERE station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while deleting station.", e);
        }
    }

    public int countAll() {
        return count("SELECT COUNT(*) FROM charging_stations");
    }

    private int count(String sql) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while counting stations.", e);
        }
    }
}
