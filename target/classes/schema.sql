CREATE TABLE IF NOT EXISTS orders (
    email VARCHAR(255) PRIMARY KEY,
    client_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    ord_type VARCHAR(50) NOT NULL,
    van_type VARCHAR(50) NOT NULL,
    base_price DOUBLE NOT NULL,
    active_orders INT DEFAULT 1,
    discount DOUBLE DEFAULT 0,
    paid BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS order_options (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_email VARCHAR(255) NOT NULL,
    loader_name VARCHAR(255) NOT NULL,
    loader_price_per_hour DOUBLE NOT NULL,
    loader_rental_hours DOUBLE NOT NULL,
    FOREIGN KEY (order_email) REFERENCES orders(email) ON DELETE CASCADE
);
