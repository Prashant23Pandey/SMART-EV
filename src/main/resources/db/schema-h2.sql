-- ===================================================================
--  SMART EV CHARGING - Extended H2 schema (auto-run on startup)
--  Tables are dropped & recreated so every start has a clean demo DB.
-- ===================================================================

DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS waitlist;
DROP TABLE IF EXISTS favourite_stations;
DROP TABLE IF EXISTS reviews;
DROP TABLE IF EXISTS energy_records;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS charging_sessions;
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS charging_slots;
DROP TABLE IF EXISTS chargers;
DROP TABLE IF EXISTS charging_stations;
DROP TABLE IF EXISTS vehicles;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    user_id          INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    email            VARCHAR(120) NOT NULL UNIQUE,
    password         VARCHAR(100) NOT NULL,          -- BCrypt hash
    phone            VARCHAR(20),
    role             VARCHAR(10)  NOT NULL,          -- USER | ADMIN
    registration_date TIMESTAMP   NOT NULL
);

CREATE TABLE vehicles (
    vehicle_id       INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT NOT NULL,
    vehicle_number   VARCHAR(30) NOT NULL,
    vehicle_model    VARCHAR(60),
    battery_capacity DOUBLE,                          -- kWh
    vehicle_type     VARCHAR(30),
    connector_type   VARCHAR(50) DEFAULT 'CCS-2',
    current_battery_pct DOUBLE DEFAULT 75.0,
    avg_consumption  DOUBLE DEFAULT 15.0,             -- kWh/100km
    CONSTRAINT fk_vehicle_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE charging_stations (
    station_id       INT AUTO_INCREMENT PRIMARY KEY,
    station_name     VARCHAR(120) NOT NULL,
    location         VARCHAR(120),
    address          VARCHAR(200),
    contact_number   VARCHAR(20),
    opening_time     TIME,
    closing_time     TIME,
    total_chargers   INT DEFAULT 0,
    status           VARCHAR(20) NOT NULL,            -- AVAILABLE|BUSY|CLOSED|MAINTENANCE
    latitude         DOUBLE DEFAULT 28.5355,
    longitude        DOUBLE DEFAULT 77.3910,
    rating           DOUBLE DEFAULT 4.7,
    facilities       VARCHAR(255) DEFAULT 'Restroom, Cafe, WiFi, EV Lounge',
    pricing_notes    VARCHAR(200) DEFAULT 'Transparent tariff • No idle fee for 15 mins'
);

CREATE TABLE chargers (
    charger_id       INT AUTO_INCREMENT PRIMARY KEY,
    station_id       INT NOT NULL,
    charger_number   VARCHAR(20) NOT NULL,
    charger_type     VARCHAR(20) NOT NULL,            -- AC|DC_FAST|DC_RAPID
    power_rating     DOUBLE NOT NULL,                 -- kW
    price_per_kwh    DOUBLE NOT NULL,
    status           VARCHAR(20) NOT NULL,            -- AVAILABLE|OCCUPIED|MAINTENANCE|FAULT_REPORTED|OFFLINE
    connector_type   VARCHAR(50) DEFAULT 'CCS-2',
    CONSTRAINT fk_charger_station FOREIGN KEY (station_id) REFERENCES charging_stations(station_id) ON DELETE CASCADE
);

CREATE TABLE charging_slots (
    slot_id          INT AUTO_INCREMENT PRIMARY KEY,
    charger_id       INT NOT NULL,
    station_id       INT NOT NULL,
    slot_date        DATE NOT NULL,
    start_time       TIME NOT NULL,
    end_time         TIME NOT NULL,
    booked           BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_slot_charger FOREIGN KEY (charger_id) REFERENCES chargers(charger_id) ON DELETE CASCADE,
    CONSTRAINT uq_slot UNIQUE (charger_id, slot_date, start_time)
);

CREATE TABLE bookings (
    booking_id       INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT NOT NULL,
    vehicle_id       INT,
    station_id       INT NOT NULL,
    charger_id       INT NOT NULL,
    slot_id          INT NOT NULL,
    booking_date     DATE NOT NULL,
    start_time       TIME NOT NULL,
    end_time         TIME NOT NULL,
    status           VARCHAR(20) NOT NULL,            -- PENDING|CONFIRMED|ACTIVE|COMPLETED|CANCELLED|EXPIRED
    created_at       TIMESTAMP NOT NULL,
    CONSTRAINT fk_booking_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_booking_slot FOREIGN KEY (slot_id) REFERENCES charging_slots(slot_id)
);

CREATE TABLE charging_sessions (
    session_id       INT AUTO_INCREMENT PRIMARY KEY,
    booking_id       INT NOT NULL,
    user_id          INT NOT NULL,
    charger_id       INT NOT NULL,
    start_time       TIMESTAMP,
    end_time         TIMESTAMP,
    energy_consumed  DOUBLE DEFAULT 0,                -- kWh
    charging_duration DOUBLE DEFAULT 0,               -- minutes
    total_cost       DOUBLE DEFAULT 0,
    session_status   VARCHAR(20) NOT NULL,            -- SCHEDULED|ACTIVE|COMPLETED|CANCELLED
    CONSTRAINT fk_session_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE
);

CREATE TABLE payments (
    payment_id       INT AUTO_INCREMENT PRIMARY KEY,
    booking_id       INT NOT NULL,
    amount           DOUBLE NOT NULL,
    payment_method   VARCHAR(20) NOT NULL,            -- UPI|CARD|WALLET|CASH
    payment_status   VARCHAR(20) NOT NULL,            -- SUCCESS|PENDING|FAILED
    payment_date     TIMESTAMP NOT NULL,
    reference        VARCHAR(60),
    invoice_number   VARCHAR(60),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE
);

CREATE TABLE energy_records (
    record_id        INT AUTO_INCREMENT PRIMARY KEY,
    session_id       INT NOT NULL,
    charger_id       INT NOT NULL,
    station_id       INT NOT NULL,
    energy_consumed  DOUBLE NOT NULL,
    duration_minutes DOUBLE NOT NULL,
    cost             DOUBLE NOT NULL,
    recorded_at      TIMESTAMP NOT NULL,
    CONSTRAINT fk_energy_session FOREIGN KEY (session_id) REFERENCES charging_sessions(session_id) ON DELETE CASCADE
);

CREATE TABLE reviews (
    review_id        INT AUTO_INCREMENT PRIMARY KEY,
    station_id       INT NOT NULL,
    user_id          INT NOT NULL,
    user_name        VARCHAR(100) NOT NULL,
    rating           INT NOT NULL,
    comment          VARCHAR(500),
    status           VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
    created_at       TIMESTAMP NOT NULL,
    CONSTRAINT fk_review_station FOREIGN KEY (station_id) REFERENCES charging_stations(station_id) ON DELETE CASCADE,
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE favourite_stations (
    user_id          INT NOT NULL,
    station_id       INT NOT NULL,
    created_at       TIMESTAMP NOT NULL,
    PRIMARY KEY (user_id, station_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_station FOREIGN KEY (station_id) REFERENCES charging_stations(station_id) ON DELETE CASCADE
);

CREATE TABLE waitlist (
    waitlist_id      INT AUTO_INCREMENT PRIMARY KEY,
    station_id       INT NOT NULL,
    user_id          INT NOT NULL,
    vehicle_id       INT,
    queue_position   INT NOT NULL,
    status           VARCHAR(20) NOT NULL,            -- WAITING|NOTIFIED|COMPLETED|CANCELLED
    created_at       TIMESTAMP NOT NULL,
    CONSTRAINT fk_waitlist_station FOREIGN KEY (station_id) REFERENCES charging_stations(station_id) ON DELETE CASCADE,
    CONSTRAINT fk_waitlist_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    notification_id  INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT NOT NULL,
    title            VARCHAR(150) NOT NULL,
    message          VARCHAR(500) NOT NULL,
    type             VARCHAR(30) NOT NULL,            -- BOOKING|SESSION|PAYMENT|WAITLIST|SYSTEM
    is_read          BOOLEAN NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP NOT NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    log_id           INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT,
    action           VARCHAR(100) NOT NULL,
    details          VARCHAR(500),
    ip_address       VARCHAR(50),
    created_at       TIMESTAMP NOT NULL
);
