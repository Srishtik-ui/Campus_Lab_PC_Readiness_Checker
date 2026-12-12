CREATE DATABASE IF NOT EXISTS lab_readiness;
USE lab_readiness;

CREATE TABLE labs (
    id INT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE computers (
    id INT PRIMARY KEY,
    lab_id INT NOT NULL,
    label VARCHAR(30) NOT NULL,
    status ENUM('WORKING', 'REPAIR') NOT NULL,
    UNIQUE (lab_id, label),
    FOREIGN KEY (lab_id) REFERENCES labs(id)
);

CREATE TABLE software (
    id INT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE computer_software (
    computer_id INT NOT NULL,
    software_id INT NOT NULL,
    PRIMARY KEY (computer_id, software_id),
    FOREIGN KEY (computer_id) REFERENCES computers(id),
    FOREIGN KEY (software_id) REFERENCES software(id)
);
