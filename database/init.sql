
CREATE DATABASE IF NOT EXISTS collision_db;
USE collision_db;

CREATE TABLE IF NOT EXISTS collision_events (
    id INT AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(50) NOT NULL,
    distance_cm DOUBLE NOT NULL,
    accel_g DOUBLE NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    alert_sent BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
