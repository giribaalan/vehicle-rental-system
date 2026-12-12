# Vehicle Rental System (Java + JDBC + MySQL + Swing)

A fully working desktop application built on top of the original project brief
(Customer / Vehicle / Rental modules, automated charge calculation, MySQL
storage) **plus a set of additional features** implemented end-to-end:

## ✅ Additional features implemented (beyond the base scope)

| Feature | Where |
|---|---|
| **Secure login** — passwords stored as SHA-256 hashes, never plain text | `util/PasswordUtil.java` |
| **Customer self-registration** with input validation (phone/email format) | `ui/RegisterFrame.java`, `util/ValidationUtil.java` |
| **Vehicle search & filter** (by type, max price/day) | `dao/VehicleDAO.searchAvailable()`, Browse tab |
| **Coupon / discount codes** applied at booking time | `model/Coupon.java`, `dao/CouponDAO.java`, `service/BillingService.java` |
| **Automatic late-return fee calculation** (₹300/day flat penalty) | `service/BillingService.calculateLateFee()` |
| **Booking cancellation with refund** (only before rental start date) | `service/RentalService.cancelBooking()` |
| **Vehicle maintenance logging** — mark a vehicle "Under Maintenance" with an issue log | `dao/MaintenanceDAO.java`, Admin → "Log Maintenance Issue" |
| **Admin reports** — total revenue, active-rental count, month-by-month revenue breakdown | `service/ReportService.java`, Admin → Reports tab |
| **Auto-generated text receipts/invoices** saved to `/receipts` | `util/ReceiptGenerator.java` |
| **Role-based dashboards** — separate Customer and Admin Swing UIs | `ui/CustomerDashboard.java`, `ui/AdminDashboard.java` |
| **Full vehicle CRUD** for admins (add / edit / delete / status change) | `ui/AdminDashboard.java` |

Core modules from the original brief (Customer, Vehicle, Rental, Payment,
Admin) are all present, backed by a normalized MySQL schema with foreign keys.

## Project structure

```
VehicleRentalSystem/
├── database/schema.sql          # MySQL schema + seed data (run this first)
├── pom.xml                      # Maven build (pulls in the MySQL driver)
├── src/main/java/com/vrs/
│   ├── Main.java                 # entry point
│   ├── model/                    # Customer, Vehicle, Rental, Payment, Coupon
│   ├── dao/                      # JDBC data-access classes
│   ├── service/                  # BillingService, RentalService, ReportService
│   ├── util/                     # PasswordUtil, ReceiptGenerator, ValidationUtil
│   └── ui/                       # Swing screens (Login, Register, Customer/Admin dashboards)
└── receipts/                     # generated invoices land here at runtime
```

## Setup

### 1. Database

Install MySQL (or MySQL Workbench) and run:

```bash
mysql -u root -p < database/schema.sql
```

This creates `Vehicle_Rental_DB` with all tables and seeds:
- 6 sample vehicles
- 2 sample coupons (`WELCOME10`, `FESTIVE20`)
- 1 admin login → **username: `admin`  password: `admin123`**

### 2. Configure the connection

`dao/DBConnection.java` reads the DB URL/user/password from environment
variables (with sensible localhost defaults):

```bash
export VRS_DB_URL="jdbc:mysql://localhost:3306/Vehicle_Rental_DB?useSSL=false&serverTimezone=UTC"
export VRS_DB_USER="root"
export VRS_DB_PASS="your_mysql_password"
```

Or just edit the defaults directly in that file.

### 3. Build & run

**Option A — Maven (recommended, handles the MySQL driver automatically):**

```bash
mvn clean package
java -jar target/vehicle-rental-system.jar
```

**Option B — Plain javac (no Maven):**

1. Download `mysql-connector-j-8.4.0.jar` and place it in `lib/`.
2. Compile:
   ```bash
   javac -d out -encoding UTF-8 $(find src -name "*.java")
   ```
3. Run:
   ```bash
   java -cp "out:lib/mysql-connector-j-8.4.0.jar" com.vrs.Main
   ```
   (On Windows, use `;` instead of `:` in the classpath.)

> The code itself only depends on `java.sql` at compile time — it has **no
> compile-time dependency on the MySQL driver** — so it builds cleanly even
> without the connector jar present. The driver is only needed on the
> **runtime** classpath to actually connect to MySQL.

### 4. Log in

- **Admin:** username `admin`, password `admin123` — manage vehicles, view all
  rentals, generate revenue reports.
- **Customer:** register a new account from the login screen, then browse
  vehicles, book, return, cancel, and download receipts.

## Tech stack

Java 17+ · Swing (UI) · JDBC · MySQL 8 · Maven (optional build)

## Notes for your presentation / viva

- The **Research Gap** and **Existing System** slides in your original deck
  map directly onto the features above (no automated availability tracking →
  `status` column + search/filter; error-prone billing → `BillingService`;
  no history tracking → the "My Bookings" / "All Rentals" tabs).
- The **Future Enhancement** slide items (online payment, GPS tracking, AI
  recommendations, cloud DB, mobile app) are intentionally left as stated
  future work — this build focuses on shipping a working, defensible core
  plus the discount/late-fee/reporting/maintenance features that are
  realistic to demo live.
