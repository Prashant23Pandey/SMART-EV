# 🔌 API / ROUTE DOCUMENTATION — Smart EV Charging

This is a **server-rendered Thymeleaf web app**, not a JSON REST API. Each route
below returns an HTML page or performs an action (POST) and redirects back with a
flash message. All business logic lives in Java services backed by raw JDBC.

**Base URL:** `http://localhost:8080`

### Access rules
| Prefix | Guard | Behaviour if unauthorised |
|--------|-------|---------------------------|
| public (`/`, `/about`, `/stations*`, `/login`, `/register`) | none | — |
| `/user/**` | `AuthInterceptor` (must be logged in) | redirect → `/login?redirect=<url>` |
| `/admin/**` | `AdminInterceptor` (must be `ADMIN`) | redirect → `/access-denied` |

Session attribute `loggedInUser` holds the current user. Passwords are BCrypt-hashed.

---

## 🌐 Public routes (PublicController / AuthController)

| Method | Path | Purpose | Params |
|--------|------|---------|--------|
| GET | `/` | Home page — hero, live stats, recommended station, features | — |
| GET | `/about` | About the project | — |
| GET | `/stations` | Station list with search/filter | `location`, `chargerType`, `minAvailable`, `maxPrice` (all optional) |
| GET | `/stations/{id}` | Station details + its chargers and availability | path `id` |
| GET | `/access-denied` | Friendly "not allowed" page | — |
| GET | `/login` | Login form (shows demo credentials) | `redirect` (optional) |
| POST | `/login` | Authenticate | `email`, `password` → sets session, redirects by role |
| GET | `/register` | Registration form | — |
| POST | `/register` | Create a new `USER` (hashes password) | `name`, `email`, `password`, `phone` |
| GET | `/logout` | Invalidate session | — |

---

## 👤 User routes (`/user`, UserController) — login required

| Method | Path | Purpose | Params |
|--------|------|---------|--------|
| GET | `/user/dashboard` | User dashboard — bookings, active charge, energy, spend, upcoming booking | — |
| GET | `/user/vehicles` | List & manage the user's EVs | — |
| POST | `/user/vehicles/add` | Add a vehicle | `vehicleNumber`, `vehicleModel`, `batteryCapacity`, `vehicleType` |
| POST | `/user/vehicles/delete/{id}` | Delete a vehicle (ownership-checked) | path `id` |
| GET | `/user/find-station` | Smart station search + recommendations | `location`, `chargerType`, `minAvailable`, `maxPrice` |
| GET | `/user/book` | Booking form — cascading station → charger → slot picker | `stationId`, `chargerId`, `date` |
| POST | `/user/book` | Create a booking (validates conflicts) | `chargerId`, `slotId`, `vehicleId`?, `date`, `startTime`, `endTime` |
| GET | `/user/bookings` | The user's bookings | — |
| POST | `/user/bookings/cancel/{id}` | Cancel booking and release the slot | path `id` |
| GET | `/user/session` | Active/scheduled charging session view | — |
| POST | `/user/session/start` | Start charging → charger OCCUPIED, session ACTIVE | `bookingId` |
| POST | `/user/session/end` | End charging → records energy, duration & cost (`energy × pricePerKwh`), frees charger | `bookingId`, `energyConsumed` |
| GET | `/user/history` | Charging + payment history | — |
| GET | `/user/payment/{bookingId}` | Payment form for a completed session | path `bookingId` |
| POST | `/user/payment/{bookingId}` | Simulated payment (polymorphic) | `paymentMethod` (`UPI`/`CARD`/`WALLET`/`CASH`) |
| GET | `/user/invoice/{bookingId}` | Receipt/invoice (ownership-checked) | path `bookingId` |
| GET | `/user/profile` | Profile view | — |
| POST | `/user/profile` | Update profile / change password | `name`, `phone`, `newPassword`? |

---

## 🛠 Admin routes (`/admin`, AdminController) — ADMIN only

| Method | Path | Purpose | Params |
|--------|------|---------|--------|
| GET | `/admin/dashboard` | Stat cards + Chart.js (energy by station/hour), active sessions, recent bookings | — |
| GET | `/admin/users` | View all users | — |
| POST | `/admin/users/delete/{id}` | Delete a user | path `id` |
| GET | `/admin/stations` | Manage stations | — |
| POST | `/admin/stations/add` | Add a station | station fields (`stationName`, `location`, `address`, `contactNumber`, `openingTime`, `closingTime`, `status`) |
| POST | `/admin/stations/update/{id}` | Update a station | path `id` + station fields |
| POST | `/admin/stations/delete/{id}` | Delete/deactivate a station | path `id` |
| GET | `/admin/chargers` | Manage chargers | — |
| POST | `/admin/chargers/add` | Add a charger (bumps station `total_chargers`) | `stationId`, `chargerNumber`, `chargerType`, `powerRating`, `pricePerKwh`, `status` |
| POST | `/admin/chargers/status/{id}` | Change charger status | path `id`, `status` |
| POST | `/admin/chargers/delete/{id}` | Delete a charger | path `id` |
| GET | `/admin/slots` | View/generate slots for a station+charger+date | `stationId`, `chargerId`, `date` |
| GET | `/admin/bookings` | View all bookings | — |
| POST | `/admin/bookings/cancel/{id}` | Cancel any booking (releases slot) | path `id` |
| GET | `/admin/sessions` | Monitor all charging sessions | — |
| GET | `/admin/energy` | Energy monitoring — today/week/month, by station/charger/hour, rule-based insights | — |
| GET | `/admin/reports` | Reports page — revenue + payment list | — |
| GET | `/admin/reports/export` | **CSV download** (File Handling) | `type` = `sessions` \| `bookings` \| `energy` |
| POST | `/admin/payments/confirm/{id}` | Mark a PENDING payment as SUCCESS | path `id` |

### CSV export response (`/admin/reports/export`)
Returns `text/csv` with `Content-Disposition: attachment; filename="charging_sessions_<timestamp>.csv"`.
The file is written to `./reports` using `File`/`FileWriter`/`BufferedWriter` and
streamed to the browser as a real download.

---

## ⚠️ Error handling

`GlobalExceptionHandler` (`@ControllerAdvice`) maps custom exceptions
(`UserNotFoundException`, `InvalidBookingException`, `ChargerUnavailableException`,
`SlotAlreadyBookedException`, `AuthenticationException`, `DatabaseException`) to a
friendly `error` view — raw Java stack traces are never shown to users. Booking and
payment actions catch exceptions and return a flash `error` message instead.
