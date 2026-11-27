# 🗄 DATABASE — Smart EV Charging Station Management System

This document describes the database, its tables, keys, relationships and setup.

- **Default database:** H2 (embedded, file-based) — zero install, runs instantly.
- **Production-ready:** MySQL 8 (switchable via the `mysql` Spring profile).

Both schemas are identical in structure. Only the vendor-specific DDL differs
(H2 uses `AUTO_INCREMENT`; MySQL adds `ENGINE=InnoDB` and creates the database).

Schema files:
- `src/main/resources/db/schema-h2.sql`
- `src/main/resources/db/schema-mysql.sql`

---

## 🔧 Connection (JDBC)

The app connects with **raw JDBC** through a Spring-managed `DataSource`
(no JPA/Hibernate). Every repository uses `PreparedStatement` + `ResultSet`
inside try-with-resources, so connections always close and SQL injection is
prevented by parameter binding.

**H2 (default)** — `application.properties`
```
spring.datasource.url=jdbc:h2:file:./data/smartev;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.sql.init.schema-locations=classpath:db/schema-h2.sql
spring.sql.init.mode=always
```
The H2 web console is enabled at `http://localhost:8080/h2-console`
(JDBC URL `jdbc:h2:file:./data/smartev`, user `sa`, blank password).

**MySQL** — `application-mysql.properties`
```
spring.datasource.url=jdbc:mysql://localhost:3306/smart_ev_charging
spring.datasource.username=root
spring.datasource.password=your_mysql_password
spring.sql.init.mode=never
```
With MySQL, run the schema script yourself first (see Setup below); the app
does not auto-create tables.

---

## 🗂 Tables

| Table | Purpose | Primary Key | Key Foreign Keys |
|-------|---------|-------------|------------------|
| `users` | EV owners and admins | `user_id` | — |
| `vehicles` | EVs owned by a user | `vehicle_id` | `user_id → users` (ON DELETE CASCADE) |
| `charging_stations` | Physical stations | `station_id` | — |
| `chargers` | Individual chargers at a station | `charger_id` | `station_id → charging_stations` (ON DELETE CASCADE) |
| `charging_slots` | Bookable time windows per charger | `slot_id` | `charger_id → chargers` (ON DELETE CASCADE) |
| `bookings` | A user's reservation of a slot | `booking_id` | `user_id → users`, `slot_id → charging_slots` |
| `charging_sessions` | Actual charge event for a booking | `session_id` | `booking_id → bookings` (ON DELETE CASCADE) |
| `payments` | Simulated payment for a booking | `payment_id` | `booking_id → bookings` (ON DELETE CASCADE) |
| `energy_records` | Aggregatable energy log per session | `record_id` | `session_id → charging_sessions` (ON DELETE CASCADE) |

### Column detail

**users** — `name`, `email` (UNIQUE), `password` (BCrypt hash, never plain text),
`phone`, `role` (`USER` / `ADMIN`), `registration_date`.

**vehicles** — `vehicle_number`, `vehicle_model`, `battery_capacity`, `vehicle_type`.

**charging_stations** — `station_name`, `location`, `address`, `contact_number`,
`opening_time`, `closing_time`, `total_chargers` (kept in sync by the repository
whenever a charger is added/removed), `status` (`AVAILABLE`/`BUSY`/`CLOSED`/`MAINTENANCE`).
Available-charger count is derived by a correlated subquery over `chargers`.

**chargers** — `charger_number`, `charger_type` (`AC`/`DC_FAST`/`DC_RAPID`),
`power_rating`, `price_per_kwh`, `status` (`AVAILABLE`/`OCCUPIED`/`MAINTENANCE`/`OFFLINE`).

**charging_slots** — `slot_date`, `start_time`, `end_time`, `booked` (boolean).
A **UNIQUE constraint** `uq_slot (charger_id, slot_date, start_time)` guarantees
the same charger+date+hour cannot be duplicated at the database level — the last
line of defence against double-booking (the service layer also checks overlaps).

**bookings** — `booking_date`, `start_time`, `end_time`, `status`
(`PENDING`/`CONFIRMED`/`CANCELLED`/`COMPLETED`), `created_at`, plus optional
`vehicle_id`.

**charging_sessions** — `start_time`, `end_time` (DATETIME), `energy_consumed` (kWh),
`charging_duration` (minutes), `total_cost`, `session_status`
(`SCHEDULED`/`ACTIVE`/`COMPLETED`/`CANCELLED`). Cost = `energy_consumed × price_per_kwh`.

**payments** — `amount`, `payment_method` (`UPI`/`CARD`/`WALLET`/`CASH`),
`payment_status` (`SUCCESS`/`PENDING`/`FAILED`), `payment_date`, `reference`.

**energy_records** — `energy_consumed`, `duration_minutes`, `cost`, `recorded_at`
plus denormalised `charger_id` / `station_id` so energy can be aggregated by
station, by charger and by hour for the monitoring charts.

---

## 🔗 Entity Relationships (ERD)

```
users
 ├──< vehicles
 ├──< bookings >── charging_slots >── chargers >── charging_stations
 │                     └── (slot belongs to a charger at a station)
 └──< charging_sessions (one per booking)
            └──< energy_records

bookings
 ├──< charging_sessions
 └──< payments
```

In words:
- A **USER** has many **VEHICLES**, many **BOOKINGS**, and through bookings many
  **CHARGING_SESSIONS** and **PAYMENTS**.
- A **STATION** has many **CHARGERS**; each charger has many **CHARGING_SLOTS**;
  slots are referenced by **BOOKINGS**.
- A **BOOKING** produces one **CHARGING_SESSION** and (optionally) one **PAYMENT**.
- A completed session writes one **ENERGY_RECORD** for aggregation/reporting.

---

## 🚀 Setup

### H2 (default — nothing to do)
Just run the app:
```
./mvnw spring-boot:run          # macOS / Linux
mvnw.cmd spring-boot:run        # Windows
```
On first start the tables are created from `schema-h2.sql` and demo data is
seeded by `DataSeeder` (only when the `users` table is empty). Data lives in
`./data/smartev*`; delete that folder to reset everything.

### MySQL
1. Create the database and tables:
   ```
   mysql -u root -p < src/main/resources/db/schema-mysql.sql
   ```
   This creates the `smart_ev_charging` database (utf8mb4) and all nine tables.
2. Set your credentials in `src/main/resources/application-mysql.properties`.
3. Run with the MySQL profile:
   ```
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
   ```
   Demo data is seeded automatically on first run.

---

## 🔐 Demo accounts (seeded, BCrypt-hashed)

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@smartev.com` | `admin123` |
| User | `rahul@smartev.com` | `user123` |
| User | `priya@smartev.com` | `user123` |
