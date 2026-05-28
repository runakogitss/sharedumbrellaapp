-- 1. Create and use your new database
CREATE DATABASE IF NOT EXISTS shareumbrella_dbms;
USE shareumbrella_dbms;

-- 2. Create the tables
CREATE TABLE users (
    uid INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    gender VARCHAR(10),
    account_status VARCHAR(20) DEFAULT 'ACTIVE',
    credit_score INT DEFAULT 100, 
    balance DECIMAL(10, 2) DEFAULT 0.00
);

CREATE TABLE stations (
    station_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 8),
    longitude DECIMAL(11, 8),
    capacity INT NOT NULL,
    available_quantity INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'OPERATIONAL'
);

CREATE TABLE umbrellas (
    umbrella_id INT AUTO_INCREMENT PRIMARY KEY,
    qr_code VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(50) DEFAULT 'Standard', 
    status VARCHAR(20) DEFAULT 'AVAILABLE', 
    current_station_id INT,
    FOREIGN KEY (current_station_id) REFERENCES stations(station_id) ON DELETE SET NULL
);

CREATE TABLE rental_records (
    record_id INT AUTO_INCREMENT PRIMARY KEY,
    uid INT NOT NULL,
    umbrella_id INT NOT NULL,
    start_station_id INT NOT NULL,
    end_station_id INT DEFAULT NULL,
    start_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMP NULL DEFAULT NULL,
    duration_minutes INT DEFAULT 0,
    fee DECIMAL(10, 2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT 'ONGOING',
    FOREIGN KEY (uid) REFERENCES users(uid),
    FOREIGN KEY (umbrella_id) REFERENCES umbrellas(umbrella_id),
    FOREIGN KEY (start_station_id) REFERENCES stations(station_id),
    FOREIGN KEY (end_station_id) REFERENCES stations(station_id)
);

-- 3. Insert Sample Data exactly as per MySQL Workbench Screenshot
INSERT INTO users (username, name, phone, password, gender, account_status, credit_score, balance) VALUES
('ben_anderson', 'Ben Anderson', '+86 229 99 10 0091', 'benanderson123!', 'Male', 'ACTIVE', 100, 15.00);

-- Additional test user for demo
INSERT INTO users (username, name, phone, password, gender, account_status, credit_score, balance) VALUES
('runakoreynard', 'Runako Reynard', '+86 1876543210', 'dbmsmustGETA', 'Male', 'ACTIVE', 110, 50.00);

INSERT INTO stations (name, address, latitude, longitude, capacity, available_quantity) VALUES 
('Library Station', 'Building A, Campus North', 22.3512, 113.5423, 20, 10),
('Tianhe Station', 'No. 30 Beijing Road', 23.1291, 113.2644, 15, 5);

INSERT INTO umbrellas (qr_code, type, status, current_station_id) VALUES 
('QR_UMB_001', 'Folding', 'AVAILABLE', 1),
('QR_UMB_002', 'Long-handle', 'AVAILABLE', 1),
('QR_UMB_003', 'Folding', 'AVAILABLE', 2);

-- To check the users documentation!
SELECT * FROM users;