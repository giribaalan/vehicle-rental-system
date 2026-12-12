-- ============================================================
-- Vehicle_Rental_DB  -- Full schema with extended features
-- ============================================================
DROP DATABASE IF EXISTS Vehicle_Rental_DB;
CREATE DATABASE Vehicle_Rental_DB;
USE Vehicle_Rental_DB;

-- ---------------- Admin ----------------
CREATE TABLE admins (
    admin_id      INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(256) NOT NULL
);

-- ---------------- Customer ----------------
CREATE TABLE customers (
    customer_id   INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    phone         VARCHAR(15)  NOT NULL,
    address       VARCHAR(255),
    email         VARCHAR(100) UNIQUE,
    username      VARCHAR(50)  UNIQUE NOT NULL,
    password_hash VARCHAR(256) NOT NULL,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------- Vehicle ----------------
CREATE TABLE vehicles (
    vehicle_id    INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_name  VARCHAR(100) NOT NULL,
    type          VARCHAR(30)  NOT NULL,          -- Car / Bike
    rent_per_day  DECIMAL(10,2) NOT NULL,
    status        ENUM('Available','Rented','Maintenance') DEFAULT 'Available'
);

-- ---------------- Rental ----------------
CREATE TABLE rentals (
    rental_id       INT AUTO_INCREMENT PRIMARY KEY,
    customer_id     INT NOT NULL,
    vehicle_id      INT NOT NULL,
    start_date      DATE NOT NULL,
    end_date        DATE NOT NULL,
    actual_return_date DATE NULL,
    base_amount     DECIMAL(10,2) NOT NULL,
    discount_amount DECIMAL(10,2) DEFAULT 0,
    late_fee        DECIMAL(10,2) DEFAULT 0,
    total_amount    DECIMAL(10,2) NOT NULL,
    coupon_code     VARCHAR(30) NULL,
    status          ENUM('Active','Completed','Cancelled') DEFAULT 'Active',
    FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    FOREIGN KEY (vehicle_id)  REFERENCES vehicles(vehicle_id)
);

-- ---------------- Payment ----------------
CREATE TABLE payments (
    payment_id    INT AUTO_INCREMENT PRIMARY KEY,
    rental_id     INT NOT NULL,
    amount        DECIMAL(10,2) NOT NULL,
    payment_date  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    payment_mode  VARCHAR(20) DEFAULT 'Cash',      -- Cash / Card / UPI
    status        ENUM('Paid','Pending','Refunded') DEFAULT 'Paid',
    FOREIGN KEY (rental_id) REFERENCES rentals(rental_id)
);

-- ---------------- Coupon (extra feature: discounts) ----------------
CREATE TABLE coupons (
    coupon_id       INT AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(30) UNIQUE NOT NULL,
    discount_percent DECIMAL(5,2) NOT NULL,
    valid_until     DATE NOT NULL,
    active          BOOLEAN DEFAULT TRUE
);

-- ---------------- Maintenance Log (extra feature) ----------------
CREATE TABLE maintenance_log (
    log_id       INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id   INT NOT NULL,
    description  VARCHAR(255) NOT NULL,
    log_date     DATE NOT NULL,
    resolved     BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id)
);

-- ---------------- Seed data ----------------
INSERT INTO admins (username, password_hash) VALUES
('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9'); -- password: admin123 (SHA-256)

INSERT INTO vehicles (vehicle_name, type, rent_per_day, status) VALUES
('Toyota Innova', 'Car', 1800.00, 'Available'),
('Hyundai i20', 'Car', 1200.00, 'Available'),
('Honda City', 'Car', 1500.00, 'Available'),
('Toyota Fortuner', 'Car', 5000.00, 'Available'),
('Renault Kwid', 'Car', 1000.00, 'Available'),
('Royal Enfield Classic 350', 'Bike', 700.00, 'Available'),
('Honda Dio', 'Bike', 400.00, 'Available'),
('TVS Jupiter', 'Bike', 350.00, 'Available'),
('Honda Activa', 'Bike', 300.00, 'Available');

INSERT INTO coupons (code, discount_percent, valid_until, active) VALUES
('WELCOME10', 10.00, '2026-12-31', TRUE),
('FESTIVE20', 20.00, '2026-12-31', TRUE);
