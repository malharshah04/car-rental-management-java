-- Database for the car rental management system
-- Import with: mysql -u root -p < database/rentcar.sql

CREATE DATABASE IF NOT EXISTS rentcar;
USE rentcar;

CREATE TABLE IF NOT EXISTS login (
  login_id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(255),
  password VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS carregistration (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  car_no    VARCHAR(255),
  make      VARCHAR(255),
  model     VARCHAR(255),
  available VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS customer (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  cust_id VARCHAR(255),
  name    VARCHAR(255),
  address TINYTEXT,
  mobile  VARCHAR(15)
);

CREATE TABLE IF NOT EXISTS rental (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  car_id  VARCHAR(255),
  cust_id VARCHAR(255),
  fee     INT,
  date    VARCHAR(255),
  due     VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS returncar (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  carid       VARCHAR(255),
  custid      VARCHAR(255),
  return_date VARCHAR(255),
  elap        INT,
  fine        INT
);

-- First login, for trying the app: admin / admin123
INSERT INTO login (username, password)
SELECT 'admin', 'admin123' WHERE NOT EXISTS (SELECT 1 FROM login);
