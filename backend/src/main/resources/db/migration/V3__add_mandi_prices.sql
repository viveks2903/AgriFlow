CREATE TABLE mandi_prices (
    id                          VARCHAR(36) PRIMARY KEY,
    state                       VARCHAR(100) NOT NULL,
    district                    VARCHAR(100) NOT NULL,
    mandi_name                  VARCHAR(200) NOT NULL,
    crop_type                   VARCHAR(50) NOT NULL,
    variety                     VARCHAR(120),
    price_date                  DATE NOT NULL,
    min_price_rs_per_quintal    DOUBLE PRECISION,
    max_price_rs_per_quintal    DOUBLE PRECISION,
    modal_price_rs_per_quintal  DOUBLE PRECISION NOT NULL,
    arrival_quantity_tonnes     DOUBLE PRECISION,
    source                      VARCHAR(30) NOT NULL DEFAULT 'SIMULATED',
    created_at                  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (state, district, mandi_name, crop_type, price_date)
);

CREATE INDEX idx_mandi_prices_location_date
    ON mandi_prices(state, district, price_date);

CREATE INDEX idx_mandi_prices_crop_date
    ON mandi_prices(crop_type, price_date);
