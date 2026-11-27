CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255),
    role VARCHAR(20) NOT NULL,
    location_label VARCHAR(200),
    latitude DOUBLE,
    longitude DOUBLE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CHECK (role IN ('OWNER', 'CUSTOMER'))
);

CREATE TABLE oauth_identities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    issuer VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    UNIQUE (issuer, subject),
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE properties (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    nightly_price DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    max_guests INT NOT NULL,
    time_zone VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL,
    street VARCHAR(160) NOT NULL,
    unit VARCHAR(40),
    neighborhood VARCHAR(100),
    city VARCHAR(100) NOT NULL,
    region VARCHAR(100) NOT NULL,
    postal_code VARCHAR(24) NOT NULL,
    country VARCHAR(2) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES users(id),
    CHECK (nightly_price > 0 AND max_guests > 0)
);

CREATE INDEX properties_city ON properties (active, city);
CREATE INDEX properties_neighborhood ON properties (active, neighborhood);

CREATE TABLE property_images (
    property_id BIGINT NOT NULL,
    display_order INT NOT NULL,
    photo_url VARCHAR(2048) NOT NULL,
    PRIMARY KEY (property_id, display_order),
    FOREIGN KEY (property_id) REFERENCES properties(id)
);

CREATE TABLE reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    property_id BIGINT NOT NULL,
    guest_id BIGINT NOT NULL,
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    guests INT NOT NULL,
    nightly_price DECIMAL(10,2) NOT NULL,
    total DECIMAL(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    time_zone VARCHAR(100) NOT NULL,
    property_title VARCHAR(120) NOT NULL,
    property_address VARCHAR(600) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    cancelled_at TIMESTAMP(6),
    FOREIGN KEY (property_id) REFERENCES properties(id),
    FOREIGN KEY (guest_id) REFERENCES users(id),
    CHECK (check_out > check_in AND guests > 0)
);

CREATE INDEX reservations_availability ON reservations (property_id, cancelled_at, check_in, check_out);
CREATE INDEX reservations_guest ON reservations (guest_id, id);

CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL UNIQUE,
    rating INT NOT NULL,
    comment VARCHAR(2000),
    created_at TIMESTAMP(6) NOT NULL,
    FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CHECK (rating BETWEEN 1 AND 5)
);

CREATE TABLE geocode_cache (
    lookup_key VARCHAR(64) PRIMARY KEY,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL
);
