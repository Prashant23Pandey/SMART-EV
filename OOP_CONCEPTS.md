# ☕ OOP Concepts — Where Each One Is Used

This document maps every required Java/OOP concept to the exact place in the code, so it is easy to explain during a viva.

---

## 1. Classes and Objects
Meaningful domain classes model the real system. Each is instantiated (object) at runtime and mapped from database rows.

| Class | File | Represents |
|-------|------|-----------|
| `User`, `Admin`, `EVUser` | `model/User.java`, `Admin.java`, `EVUser.java` | People who log in |
| `Vehicle` | `model/Vehicle.java` | A user's EV |
| `ChargingStation` | `model/ChargingStation.java` | A physical station |
| `Charger`, `ACCharger`, `DCCharger` | `model/Charger.java`, `ACCharger.java`, `DCCharger.java` | Charging units |
| `ChargingSlot` | `model/ChargingSlot.java` | A bookable time slot |
| `Booking` | `model/Booking.java` | A user's reservation |
| `ChargingSession` | `model/ChargingSession.java` | An actual charge event |
| `Payment` + subclasses | `model/Payment.java` | A simulated payment |
| `EnergyRecord` | `model/EnergyRecord.java` | An energy reading |

---

## 2. Encapsulation
All model fields are **private** and exposed through **public getters/setters**. Business rules that should not be set arbitrarily are computed, not stored.

- Example: `ChargingStation.getUtilization()` computes occupied% from totals instead of storing it (`model/ChargingStation.java`).
- Example: `ChargingSession.calculateCost()` keeps the cost rule inside the object (`model/ChargingSession.java`).
- Passwords are only ever stored as BCrypt hashes (`util/PasswordUtil.java`).

---

## 3. Inheritance
Two clear hierarchies:

**Users**
```
User (abstract)
 ├── Admin      -> dashboardRoute() = /admin/dashboard, describe() = "Station Operator"
 └── EVUser     -> dashboardRoute() = /user/dashboard, describe() = "EV Owner"
```
Files: `model/User.java`, `model/Admin.java`, `model/EVUser.java`.

**Chargers**
```
Charger (abstract)
 ├── ACCharger  -> estimateChargeMinutes() uses 90% efficiency
 └── DCCharger  -> estimateChargeMinutes() uses 95% efficiency (Fast/Rapid)
```
Files: `model/Charger.java`, `model/ACCharger.java`, `model/DCCharger.java`.

**Payments**
```
Payment (abstract)
 ├── UpiPayment, CardPayment, WalletPayment  -> process() = SUCCESS immediately
 └── CashPayment                             -> process() = PENDING (paid at station)
```
Files: `model/Payment.java` and the four subclasses.

---

## 4. Polymorphism
The **same call behaves differently** based on the runtime object type.

- `User.dashboardRoute()` — after login the controller calls it once and the user is sent to the correct dashboard (`controller/AuthController.java`).
- `Charger.estimateChargeMinutes()` — overridden by AC vs DC.
- `Payment.process()` — `PaymentService.pay()` holds only the abstract `Payment` type and calls `process()`; the concrete UPI/Card/Wallet/Cash behaviour is chosen at runtime (`service/PaymentService.java`).
- **Factories** create the right subclass from stored data: `UserFactory`, `ChargerFactory`, `PaymentFactory` (`model/*Factory.java`). A DB row with role `ADMIN` becomes an `Admin` object automatically in `UserRepository.mapRow()`.

---

## 5. Abstraction
Abstract classes define *what* without *how*:
- `abstract class User` with `abstract dashboardRoute()` / `describe()` — you can never instantiate a bare "User".
- `abstract class Charger` with `abstract estimateChargeMinutes()`.
- `abstract class Payment` with `abstract process()`.

Service interfaces are implicit through layered design: controllers depend on services, services depend on repositories, each hiding the layer below.

---

## 6. Exception Handling
Custom exceptions in `exception/`:
- `DatabaseException` — wraps every `SQLException` in the repositories.
- `UserNotFoundException`, `AuthenticationException`
- `InvalidBookingException`, `ChargerUnavailableException`, `SlotAlreadyBookedException`

`GlobalExceptionHandler` (`@ControllerAdvice`) catches them and renders a **friendly error page** instead of a raw Java stack trace (`exception/GlobalExceptionHandler.java`).

`try / catch / finally` (via try-with-resources) is used throughout JDBC code — see any repository, e.g. `repository/UserRepository.java`.

---

## 7. Collections
Used where they logically fit:
- `ArrayList` / `List` — every repository returns `List<...>` (users, stations, bookings…).
- `LinkedHashSet` — distinct charger types per station in `service/RecommendationService.java` (ordered, no duplicates).
- `Optional` — safe lookups (`findByEmail`, `findById`) across repositories and services.
- Java Streams — `.stream().limit(5)`, `.max(...)` in dashboard and insights logic.

---

## 8. JDBC (Database Connectivity)
Every repository demonstrates the full JDBC flow **without** JPA/Hibernate:

```
DataSource -> Connection -> PreparedStatement -> ResultSet -> map to object
```
- `Connection` obtained from the injected pooled `DataSource`.
- `PreparedStatement` with `?` parameters — **prevents SQL injection**.
- `ResultSet` rows mapped into model objects (via factories for polymorphic types).
- `try-with-resources` auto-closes resources; `SQLException` is translated to `DatabaseException`.
- Generated keys read with `PreparedStatement.RETURN_GENERATED_KEYS`.
- Helper conversions (`java.time` ↔ `java.sql`) in `util/JdbcUtil.java`.

Best file to show in a viva: **`repository/UserRepository.java`**.

---

## 9. File Handling
`service/ReportService.java` writes **real CSV files** using:
- `java.io.File` — locate/create the `./reports` directory.
- `java.io.FileWriter` + `java.io.BufferedWriter` — write header + rows.
- `try-with-resources` — the writer is always closed.

Three useful exports: charging sessions, bookings, energy consumption. The admin downloads them via `AdminController.export()` which streams the generated file back as an attachment.

---

## 10. Comment Markers in Code
Key files contain short comments such as `// Encapsulation`, `// Inheritance`, `// Polymorphism`, `// JDBC`, `// File Handling` at the exact spot the concept appears — see the model classes and repositories.
