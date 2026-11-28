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
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC data-access for the {@code charging_stations} table with complete Delhi NCR
 * geospatial, discovery, and verification support.
 */
@Repository
public class StationRepository {

    private final DataSource dataSource;

    public StationRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String BASE_SELECT = """
            SELECT s.station_id, s.station_name, s.operator_name, s.address, s.locality,
                   s.sector, s.city, s.state, s.postal_code, s.latitude, s.longitude,
                   s.data_source, s.provider_station_id, s.verification_status,
                   s.operational_status, s.availability_status, s.total_chargers,
                   s.connector_types, s.charging_speed, s.power_kw, s.price_per_kwh,
                   s.opening_hours, s.last_verified_at, s.last_synced_at, s.created_at, s.updated_at,
                   s.location, s.contact_number, s.opening_time, s.closing_time, s.status,
                   s.rating, s.facilities, s.pricing_notes,
                   s.location_verified, s.operator_verified, s.charger_details_verified,
                   s.availability_verified, s.verification_source, s.verification_category, s.data_type,
                   CASE 
                     WHEN (SELECT COUNT(*) FROM chargers ch WHERE ch.station_id = s.station_id) > 0
                     THEN (SELECT COUNT(*) FROM chargers ch WHERE ch.station_id = s.station_id AND ch.status = 'AVAILABLE')
                     ELSE s.available_chargers
                   END AS available_chargers
            FROM charging_stations s
            """;

    private ChargingStation mapRow(ResultSet rs) throws SQLException {
        ChargingStation st = new ChargingStation();
        st.setStationId(rs.getInt("station_id"));
        st.setStationName(rs.getString("station_name"));
        st.setOperatorName(defaultString(JdbcUtil.getString(rs, "operator_name"), "Smart EV Network"));
        st.setAddress(JdbcUtil.getString(rs, "address"));
        st.setLocality(JdbcUtil.getString(rs, "locality"));
        st.setSector(JdbcUtil.getString(rs, "sector"));
        st.setCity(JdbcUtil.getString(rs, "city"));
        st.setState(defaultString(JdbcUtil.getString(rs, "state"), "Delhi NCR"));
        st.setPostalCode(JdbcUtil.getString(rs, "postal_code"));
        st.setLatitude(rs.getDouble("latitude"));
        st.setLongitude(rs.getDouble("longitude"));
        st.setDataSource(defaultString(JdbcUtil.getString(rs, "data_source"), "INTERNAL"));
        st.setProviderStationId(JdbcUtil.getString(rs, "provider_station_id"));
        st.setVerificationStatus(defaultString(JdbcUtil.getString(rs, "verification_status"), "VERIFIED"));
        st.setOperationalStatus(defaultString(JdbcUtil.getString(rs, "operational_status"), "OPERATIONAL"));
        st.setAvailabilityStatus(defaultString(JdbcUtil.getString(rs, "availability_status"), "AVAILABLE"));
        st.setTotalChargers(rs.getInt("total_chargers"));
        st.setAvailableChargers(rs.getInt("available_chargers"));
        st.setConnectorTypes(defaultString(JdbcUtil.getString(rs, "connector_types"), "CCS-2, Type 2"));
        st.setChargingSpeed(defaultString(JdbcUtil.getString(rs, "charging_speed"), "Fast (50kW)"));
        st.setPowerKw(rs.getDouble("power_kw") > 0 ? rs.getDouble("power_kw") : 50.0);
        st.setPricePerKwh(rs.getDouble("price_per_kwh") > 0 ? rs.getDouble("price_per_kwh") : 14.5);
        st.setOpeningHours(defaultString(JdbcUtil.getString(rs, "opening_hours"), "07:00 - 23:00"));
        st.setLocationVerified(rs.getBoolean("location_verified"));
        st.setOperatorVerified(rs.getBoolean("operator_verified"));
        st.setChargerDetailsVerified(rs.getBoolean("charger_details_verified"));
        st.setAvailabilityVerified(rs.getBoolean("availability_verified"));
        st.setVerificationSource(defaultString(JdbcUtil.getString(rs, "verification_source"), "DIRECTORY_RESEARCH"));
        st.setVerificationCategory(defaultString(JdbcUtil.getString(rs, "verification_category"), "PARTIALLY VERIFIED"));
        st.setDataType(defaultString(JdbcUtil.getString(rs, "data_type"), "PUBLIC_DIRECTORY"));

        Timestamp lastVer = rs.getTimestamp("last_verified_at");
        st.setLastVerifiedAt(lastVer != null ? lastVer.toLocalDateTime() : LocalDateTime.now());

        Timestamp lastSync = rs.getTimestamp("last_synced_at");
        st.setLastSyncedAt(lastSync != null ? lastSync.toLocalDateTime() : LocalDateTime.now());

        Timestamp crAt = rs.getTimestamp("created_at");
        st.setCreatedAt(crAt != null ? crAt.toLocalDateTime() : LocalDateTime.now());

        Timestamp upAt = rs.getTimestamp("updated_at");
        st.setUpdatedAt(upAt != null ? upAt.toLocalDateTime() : LocalDateTime.now());

        // Backwards compatibility fields
        st.setLocation(JdbcUtil.getString(rs, "location"));
        st.setContactNumber(JdbcUtil.getString(rs, "contact_number"));
        st.setOpeningTime(JdbcUtil.getLocalTime(rs, "opening_time"));
        st.setClosingTime(JdbcUtil.getLocalTime(rs, "closing_time"));

        String statusStr = rs.getString("status");
        try {
            st.setStatus(statusStr != null ? StationStatus.valueOf(statusStr) : StationStatus.AVAILABLE);
        } catch (IllegalArgumentException e) {
            st.setStatus(StationStatus.AVAILABLE);
        }

        st.setRating(rs.getDouble("rating") > 0 ? rs.getDouble("rating") : 4.7);
        st.setFacilities(JdbcUtil.getString(rs, "facilities"));
        st.setPricingNotes(JdbcUtil.getString(rs, "pricing_notes"));
        return st;
    }

    private String defaultString(String val, String def) {
        return (val == null || val.isBlank()) ? def : val;
    }

    public List<ChargingStation> findAll() {
        String sql = BASE_SELECT + "ORDER BY s.station_id";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list charging stations.", e);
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
            throw new DatabaseException("Unable to find charging station by id: " + id, e);
        }
        return Optional.empty();
    }

    public Optional<ChargingStation> findByProviderStationId(String providerStationId) {
        if (providerStationId == null || providerStationId.isBlank()) return Optional.empty();
        String sql = BASE_SELECT + "WHERE s.provider_station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, providerStationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to find charging station by provider id.", e);
        }
        return Optional.empty();
    }

    public List<ChargingStation> findDuplicates(String name, double lat, double lon) {
        // Proximity match within ~0.002 degrees (~200 meters) or exact normalized name
        String sql = BASE_SELECT + "WHERE (ABS(s.latitude - ?) < 0.002 AND ABS(s.longitude - ?) < 0.002) "
                                 + "OR LOWER(s.station_name) = LOWER(?)";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, lat);
            ps.setDouble(2, lon);
            ps.setString(3, name.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to check station duplicates.", e);
        }
        return list;
    }

    public List<ChargingStation> findByCity(String city) {
        String sql = BASE_SELECT + "WHERE LOWER(s.city) = LOWER(?) OR LOWER(s.location) LIKE LOWER(?) ORDER BY s.station_id";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, city.trim());
            ps.setString(2, "%" + city.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list stations by city: " + city, e);
        }
        return list;
    }

    public List<ChargingStation> findByVerificationStatus(String status) {
        String sql = BASE_SELECT + "WHERE UPPER(s.verification_status) = UPPER(?) ORDER BY s.station_id";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list stations by verification status.", e);
        }
        return list;
    }

    public int save(ChargingStation st) {
        String sql = """
            INSERT INTO charging_stations (
                station_name, operator_name, address, locality, sector, city, state, postal_code,
                latitude, longitude, data_source, provider_station_id, verification_status,
                operational_status, availability_status, total_chargers, available_chargers,
                connector_types, charging_speed, power_kw, price_per_kwh, opening_hours,
                last_verified_at, last_synced_at, location, contact_number, opening_time, closing_time,
                status, rating, facilities, pricing_notes,
                location_verified, operator_verified, charger_details_verified, availability_verified,
                verification_source, verification_category, data_type
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, st.getStationName());
            ps.setString(2, st.getOperatorName());
            ps.setString(3, st.getAddress());
            ps.setString(4, st.getLocality());
            ps.setString(5, st.getSector());
            ps.setString(6, st.getCity());
            ps.setString(7, st.getState());
            ps.setString(8, st.getPostalCode());
            ps.setDouble(9, st.getLatitude());
            ps.setDouble(10, st.getLongitude());
            ps.setString(11, st.getDataSource());
            ps.setString(12, st.getProviderStationId());
            ps.setString(13, st.getVerificationStatus());
            ps.setString(14, st.getOperationalStatus());
            ps.setString(15, st.getAvailabilityStatus());
            ps.setInt(16, st.getTotalChargers());
            ps.setInt(17, st.getAvailableChargers());
            ps.setString(18, st.getConnectorTypes());
            ps.setString(19, st.getChargingSpeed());
            ps.setDouble(20, st.getPowerKw());
            ps.setDouble(21, st.getPricePerKwh());
            ps.setString(22, st.getOpeningHours());
            ps.setTimestamp(23, Timestamp.valueOf(st.getLastVerifiedAt() != null ? st.getLastVerifiedAt() : LocalDateTime.now()));
            ps.setTimestamp(24, Timestamp.valueOf(st.getLastSyncedAt() != null ? st.getLastSyncedAt() : LocalDateTime.now()));
            ps.setString(25, st.getLocation() != null ? st.getLocation() : st.getCity());
            ps.setString(26, st.getContactNumber());
            ps.setTime(27, JdbcUtil.toSqlTime(st.getOpeningTime()));
            ps.setTime(28, JdbcUtil.toSqlTime(st.getClosingTime()));
            ps.setString(29, st.getStatus() != null ? st.getStatus().name() : "AVAILABLE");
            ps.setDouble(30, st.getRating());
            ps.setString(31, st.getFacilities());
            ps.setString(32, st.getPricingNotes());
            ps.setBoolean(33, st.isLocationVerified());
            ps.setBoolean(34, st.isOperatorVerified());
            ps.setBoolean(35, st.isChargerDetailsVerified());
            ps.setBoolean(36, st.isAvailabilityVerified());
            ps.setString(37, st.getVerificationSource() != null ? st.getVerificationSource() : "DIRECTORY_RESEARCH");
            ps.setString(38, st.getVerificationCategory() != null ? st.getVerificationCategory() : "PARTIALLY VERIFIED");
            ps.setString(39, st.getDataType() != null ? st.getDataType() : "PUBLIC_DIRECTORY");

            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            st.setStationId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to save charging station: " + st.getStationName(), e);
        }
    }

    public void update(ChargingStation st) {
        String sql = """
            UPDATE charging_stations SET 
                station_name=?, operator_name=?, address=?, locality=?, sector=?, city=?, state=?, postal_code=?,
                latitude=?, longitude=?, data_source=?, provider_station_id=?, verification_status=?,
                operational_status=?, availability_status=?, total_chargers=?, available_chargers=?,
                connector_types=?, charging_speed=?, power_kw=?, price_per_kwh=?, opening_hours=?,
                last_verified_at=?, last_synced_at=?, location=?, contact_number=?, opening_time=?, closing_time=?,
                status=?, rating=?, facilities=?, pricing_notes=?,
                location_verified=?, operator_verified=?, charger_details_verified=?, availability_verified=?,
                verification_source=?, verification_category=?, data_type=?, updated_at=CURRENT_TIMESTAMP
            WHERE station_id=?
            """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, st.getStationName());
            ps.setString(2, st.getOperatorName());
            ps.setString(3, st.getAddress());
            ps.setString(4, st.getLocality());
            ps.setString(5, st.getSector());
            ps.setString(6, st.getCity());
            ps.setString(7, st.getState());
            ps.setString(8, st.getPostalCode());
            ps.setDouble(9, st.getLatitude());
            ps.setDouble(10, st.getLongitude());
            ps.setString(11, st.getDataSource());
            ps.setString(12, st.getProviderStationId());
            ps.setString(13, st.getVerificationStatus());
            ps.setString(14, st.getOperationalStatus());
            ps.setString(15, st.getAvailabilityStatus());
            ps.setInt(16, st.getTotalChargers());
            ps.setInt(17, st.getAvailableChargers());
            ps.setString(18, st.getConnectorTypes());
            ps.setString(19, st.getChargingSpeed());
            ps.setDouble(20, st.getPowerKw());
            ps.setDouble(21, st.getPricePerKwh());
            ps.setString(22, st.getOpeningHours());
            ps.setTimestamp(23, Timestamp.valueOf(st.getLastVerifiedAt() != null ? st.getLastVerifiedAt() : LocalDateTime.now()));
            ps.setTimestamp(24, Timestamp.valueOf(st.getLastSyncedAt() != null ? st.getLastSyncedAt() : LocalDateTime.now()));
            ps.setString(25, st.getLocation() != null ? st.getLocation() : st.getCity());
            ps.setString(26, st.getContactNumber());
            ps.setTime(27, JdbcUtil.toSqlTime(st.getOpeningTime()));
            ps.setTime(28, JdbcUtil.toSqlTime(st.getClosingTime()));
            ps.setString(29, st.getStatus() != null ? st.getStatus().name() : "AVAILABLE");
            ps.setDouble(30, st.getRating());
            ps.setString(31, st.getFacilities());
            ps.setString(32, st.getPricingNotes());
            ps.setBoolean(33, st.isLocationVerified());
            ps.setBoolean(34, st.isOperatorVerified());
            ps.setBoolean(35, st.isChargerDetailsVerified());
            ps.setBoolean(36, st.isAvailabilityVerified());
            ps.setString(37, st.getVerificationSource() != null ? st.getVerificationSource() : "DIRECTORY_RESEARCH");
            ps.setString(38, st.getVerificationCategory() != null ? st.getVerificationCategory() : "PARTIALLY VERIFIED");
            ps.setString(39, st.getDataType() != null ? st.getDataType() : "PUBLIC_DIRECTORY");
            ps.setInt(40, st.getStationId());

            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to update charging station id: " + st.getStationId(), e);
        }
    }

    public void updateVerification(int stationId, String verificationStatus, String operationalStatus) {
        String sql = "UPDATE charging_stations SET verification_status=?, operational_status=?, "
                   + "last_verified_at=CURRENT_TIMESTAMP, updated_at=CURRENT_TIMESTAMP WHERE station_id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, verificationStatus);
            ps.setString(2, operationalStatus);
            ps.setInt(3, stationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to update verification status.", e);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM charging_stations WHERE station_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to delete charging station id: " + id, e);
        }
    }

    public int countAll() {
        return count("SELECT COUNT(*) FROM charging_stations");
    }

    public int countTotalChargers() {
        return count("SELECT COALESCE(SUM(total_chargers), 0) FROM charging_stations");
    }

    public int countAvailableChargers() {
        return count("SELECT COALESCE(SUM(available_chargers), 0) FROM charging_stations");
    }

    public int countByCity(String city) {
        String sql = "SELECT COUNT(*) FROM charging_stations WHERE LOWER(city) = LOWER(?) OR LOWER(location) LIKE LOWER(?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, city.trim());
            ps.setString(2, "%" + city.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count stations by city.", e);
        }
    }

    public int countByVerificationStatus(String status) {
        String sql = "SELECT COUNT(*) FROM charging_stations WHERE UPPER(verification_status) = UPPER(?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.trim());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count stations by status.", e);
        }
    }

    public int countByVerificationCategory(String category) {
        String sql = "SELECT COUNT(*) FROM charging_stations WHERE UPPER(verification_category) = UPPER(?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, category.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count stations by verification category: " + category, e);
        }
        return 0;
    }

    public int countLiveAvailabilityConfirmed() {
        String sql = "SELECT COUNT(*) FROM charging_stations WHERE availability_verified = TRUE";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count availability confirmed stations.", e);
        }
        return 0;
    }

    public int countOperationalChargers() {
        String sql = "SELECT COALESCE(SUM(total_chargers), 0) FROM charging_stations WHERE UPPER(operational_status) = 'OPERATIONAL'";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count operational chargers.", e);
        }
        return 0;
    }

    public List<ChargingStation> findManaged() {
        String sql = BASE_SELECT + "WHERE UPPER(s.data_type) = 'MANAGED_DEMO' OR s.data_source = 'INTERNAL' ORDER BY s.station_id";
        List<ChargingStation> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to list managed stations.", e);
        }
        return list;
    }

    private int count(String sql) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to count stations.", e);
        }
    }
}
