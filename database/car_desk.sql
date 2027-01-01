-- Run this once. It makes a new database, so nothing you already have is changed.
CREATE DATABASE IF NOT EXISTS car_desk CHARACTER SET utf8mb4;
USE car_desk;

CREATE TABLE IF NOT EXISTS staff (
  username  VARCHAR(50)  PRIMARY KEY,
  name      VARCHAR(100) NOT NULL,
  salt      BINARY(16)   NOT NULL,
  password  BINARY(32)   NOT NULL            -- PBKDF2, never the password itself
);

CREATE TABLE IF NOT EXISTS car (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  plate     VARCHAR(20)  NOT NULL UNIQUE,
  make      VARCHAR(40)  NOT NULL,
  model     VARCHAR(40)  NOT NULL,
  body      ENUM('Hatchback', 'Sedan', 'SUV') NOT NULL,
  colour    VARCHAR(20)  NOT NULL,
  rate      INT          NOT NULL,           -- rupees for one day
  sold      BOOLEAN      NOT NULL DEFAULT FALSE   -- off the board, but old rentals keep it
);

CREATE TABLE IF NOT EXISTS customer (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  name      VARCHAR(100) NOT NULL,
  phone     VARCHAR(20)  NOT NULL UNIQUE,
  address   VARCHAR(200) NOT NULL DEFAULT '',
  gone      BOOLEAN      NOT NULL DEFAULT FALSE
);

-- A car is out while it has a rental with no `returned` day.
CREATE TABLE IF NOT EXISTS rental (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  car       INT  NOT NULL,
  customer  INT  NOT NULL,
  starts    DATE NOT NULL,
  due       DATE NOT NULL,
  fee       INT  NOT NULL,
  returned  DATE NULL,
  fine      INT  NOT NULL DEFAULT 0,
  FOREIGN KEY (car) REFERENCES car (id),
  FOREIGN KEY (customer) REFERENCES customer (id)
);

-- Sample cars
INSERT IGNORE INTO car (plate, make, model, body, colour, rate) VALUES
  ('MH 01 AB 1204', 'Maruti', 'Swift', 'Hatchback', 'Red', 1400),
  ('MH 02 CD 7781', 'Hyundai', 'Creta', 'SUV', 'White', 2600),
  ('MH 04 EF 3090', 'Honda', 'City', 'Sedan', 'Blue', 2200),
  ('MH 12 GH 4456', 'Tata', 'Nexon', 'SUV', 'Green', 2300),
  ('MH 14 JK 9013', 'Toyota', 'Innova', 'SUV', 'Silver', 3200),
  ('MH 03 LM 6628', 'Maruti', 'Baleno', 'Hatchback', 'Yellow', 1600),
  ('MH 43 NP 2375', 'Skoda', 'Slavia', 'Sedan', 'Black', 2500),
  ('MH 05 QR 5142', 'Hyundai', 'i20', 'Hatchback', 'Blue', 1500);
