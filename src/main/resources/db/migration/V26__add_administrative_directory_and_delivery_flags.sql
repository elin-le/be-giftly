CREATE TABLE administrative_data_metadata (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    data_version VARCHAR(20) NOT NULL,
    data_through VARCHAR(20) NOT NULL
);

CREATE TABLE administrative_province (
    code VARCHAR(2) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    unit_type VARCHAR(30) NOT NULL
);

CREATE TABLE administrative_commune (
    code VARCHAR(5) PRIMARY KEY,
    province_code VARCHAR(2) NOT NULL,
    name VARCHAR(150) NOT NULL,
    unit_type VARCHAR(30) NOT NULL,
    postal_code VARCHAR(10),
    CONSTRAINT fk_administrative_commune_province
        FOREIGN KEY (province_code) REFERENCES administrative_province(code)
);

ALTER TABLE address ADD COLUMN province_code VARCHAR(2);
ALTER TABLE address ADD COLUMN commune_code VARCHAR(5);
CREATE INDEX idx_address_province_code ON address(province_code);
CREATE INDEX idx_address_commune_code ON address(commune_code);

ALTER TABLE product_variant_policy
    ADD COLUMN is_bulky BOOLEAN NOT NULL DEFAULT FALSE;