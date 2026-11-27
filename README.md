# ⚡ Smart EV Charging Station Management System

**Intelligent Java-based Energy Management Solutions**

A complete, runnable, responsive web application built with **Java 17+, Spring Boot, Spring MVC, Thymeleaf and raw JDBC**. It manages EV charging stations, chargers, bookable time slots, users, charging sessions, energy consumption, cost calculation and simulated payments — with role-based dashboards for EV owners and station operators.
## 🚀 Objectives
- Manage EV charging stations, chargers and bookable slots.
- Show live charger availability and reduce waiting time via smart recommendations.
- Let EV owners register, add vehicles, find stations, book slots, charge and pay.
- Track energy consumption (kWh), duration and exact cost per session.
- Give operators an admin dashboard with charts, monitoring and CSV reports.
- Prevent double-booking with server-side validation.

## ✨ Features
| Area | Features |
|------|----------|
| Public | Home, About, Station list/search/filter, Station details |
| Auth | Register, Login, Logout, session-based auth, role guard, BCrypt password hashing |
| User | Dashboard, My Vehicles (CRUD), Find Station, Book Slot (slot picker), My Bookings, Cancel, Start/End Charging Session, Charging History, Payment + Invoice, Profile |
| Admin | Dashboard (stat cards + charts), Manage Users/Stations/Chargers/Slots/Bookings, Sessions monitor, Energy Monitoring + insights, Reports with CSV export |
| Logic | Recommendation engine, waiting-time estimate, energy & cost calculation, simulated polymorphic payments |

## 🛠 Technology Stack
- **Backend:** Java 17+ (built/run on Java 21), Spring Boot 3.3, Spring MVC, Maven
- **Persistence:** Raw **JDBC** (`DataSource` + `PreparedStatement` + `ResultSet`) — no JPA/Hibernate, so the DB concepts stay visible
- **Frontend:** HTML5, CSS3 (responsive, media queries), JavaScript, **Thymeleaf**, Chart.js (visualization only)
- **Database:** **H2** (embedded, default — runs instantly) and **MySQL** (production-ready via a profile)
- **Security:** Session-based authentication + BCrypt password hashing (`spring-security-crypto`)

## 🧱 Architecture (Layered MVC)
```
Controller (Spring MVC)  ->  Service (business logic)  ->  Repository (raw JDBC)  ->  MySQL/H2
        |                                                          
     Thymeleaf templates (server-rendered HTML)
```
Package structure:
```
src/main/java/com/smartev/
├── controller/   PublicController, AuthController, UserController, AdminController
├── service/      User, Vehicle, Station, Charger, Slot, Booking, Session, Payment,
│                 Recommendation, EnergyManagement, Report
├── repository/   JDBC DAOs for every table
├── model/        User/Admin/EVUser, Charger/AC/DC, Payment/Upi/Card/Wallet/Cash,
│                 Vehicle, ChargingStation, ChargingSlot, Booking, ChargingSession,
│                 EnergyRecord, enums, factories
├── dto/          StationCard, dashboard stats, EnergySummary
├── exception/    custom exceptions + GlobalExceptionHandler
├── util/         JdbcUtil, PasswordUtil, SessionUtil
└── config/       WebConfig, AuthInterceptor, AdminInterceptor, DataSeeder
```

## ✅ Prerequisites
- **Java 17 or newer** (JDK). Java 21 works.
- **No Maven install needed** — a Maven Wrapper (`mvnw`) is included.
- **No database install needed** for the default H2 profile.

## ▶️ How to Run (default: H2, zero setup)
From the project root:

**Windows**
```
mvnw.cmd spring-boot:run
```
**macOS / Linux**
```
./mvnw spring-boot:run
```

Then open **http://localhost:8080**.

## Vercel prototype deployment
The root `Dockerfile` deploys the Spring Boot application using Vercel's container runtime. The hosted prototype uses an in-memory H2 database: demo changes are temporary and can reset when instances restart. Do not enter real personal or payment data. The demo accounts below are public.

Deploy from the project root with the Vercel CLI:
```
vercel deploy --prod
```

On first startup the app:
1. Creates all tables from `src/main/resources/db/schema-h2.sql`.
2. Seeds demo data (admin, users, vehicles, 3 stations, chargers) via `DataSeeder` — passwords are BCrypt-hashed.

> The H2 database is stored in `./data/smartev*`. Delete that folder to reset all data.

### 🔑 Default demo credentials
| Role | Email | Password |
|------|-------|----------|
| **Admin** | `admin@smartev.com` | `admin123` |
| **User** | `rahul@smartev.com` | `user123` |
| **User** | `priya@smartev.com` | `user123` |

## 🐬 Switching to MySQL
1. Install MySQL and create the schema:
   ```
   mysql -u root -p < src/main/resources/db/schema-mysql.sql
   ```
   (This creates the `smart_ev_charging` database and all tables.)
2. Edit `src/main/resources/application-mysql.properties` and set your MySQL username/password.
3. Run with the `mysql` profile:
   ```
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
   ```
   Demo data is seeded automatically on first run.

See **[DATABASE.md](DATABASE.md)** for the full schema and ERD.

## 🧪 Test the full workflows
**User:** Register → Login → Add Vehicle → Find Station → Book Slot → Start Charging → enter energy → End (cost auto-calculated) → Payment → Invoice → History.

**Admin:** Login → Dashboard → Add Station → Add Charger → Manage Slots → View Users/Bookings → Monitor Sessions → Energy Monitoring → Export CSV report.

**Also try:** invalid login, double-booking the same slot, cancelling a booking (releases the slot), a non-admin visiting `/admin/**` (redirected).

## 📂 Reports (File Handling)
Admin → Reports → Export produces real CSV files written with `File`/`FileWriter`/`BufferedWriter` into the `./reports` folder, and streams them to the browser as downloads.

## 📚 Documentation
- [OOP_CONCEPTS.md](OOP_CONCEPTS.md) — where each Java OOP concept is used (for viva).
- [DATABASE.md](DATABASE.md) — schema, tables, relationships and setup.
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — all routes and their purpose.

## 🔮 Future Scope
IoT-based charger monitoring, real-time charger communication, mobile app, GPS/maps integration, real payment gateway, AI-based demand prediction, renewable/solar integration and dynamic electricity pricing.

## 📸 Screenshots
_Add screenshots here after running the app (Home, Station search, Booking, User dashboard, Admin dashboard, Energy monitoring)._
