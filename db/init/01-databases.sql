-- Disposable local demo only. Two service-owned databases on one PostgreSQL instance.
CREATE DATABASE orders;
CREATE DATABASE inventory;
\connect orders
CREATE TABLE orders (
    order_id UUID PRIMARY KEY,
    sku VARCHAR(64) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 1000),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING','CONFIRMED','REJECTED'))
);
\connect inventory
CREATE TABLE stock (
    sku VARCHAR(64) PRIMARY KEY,
    available INTEGER NOT NULL CHECK (available >= 0)
);
CREATE TABLE reservations (
    order_id UUID PRIMARY KEY,
    sku VARCHAR(64) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 1000),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING','RESERVED','REJECTED'))
);
INSERT INTO stock VALUES ('DEMO-001',10);
