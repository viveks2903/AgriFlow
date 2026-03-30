CREATE TABLE farms (
    id          VARCHAR(36) PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    owner_id    VARCHAR(36),
    location_lat DOUBLE PRECISION,
    location_lng DOUBLE PRECISION,
    total_acres DOUBLE PRECISION,
    state       VARCHAR(100),
    district    VARCHAR(100),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE users (
    id          VARCHAR(36) PRIMARY KEY,
    phone       VARCHAR(15) NOT NULL UNIQUE,
    name        VARCHAR(200),
    role        VARCHAR(20) NOT NULL DEFAULT 'FARMER',
    farm_id     VARCHAR(36) REFERENCES farms(id),
    fcm_token   VARCHAR(500),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE farms ADD CONSTRAINT fk_farms_owner FOREIGN KEY (owner_id) REFERENCES users(id);

CREATE TABLE refresh_tokens (
    id          VARCHAR(36) PRIMARY KEY,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token       VARCHAR(500) NOT NULL UNIQUE,
    expires_at  TIMESTAMP NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fields (
    id          VARCHAR(36) PRIMARY KEY,
    farm_id     VARCHAR(36) NOT NULL REFERENCES farms(id) ON DELETE CASCADE,
    name        VARCHAR(200) NOT NULL,
    area_acres  DOUBLE PRECISION,
    soil_type   VARCHAR(30),
    gps_polygon TEXT,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE employees (
    id          VARCHAR(36) PRIMARY KEY,
    farm_id     VARCHAR(36) NOT NULL REFERENCES farms(id) ON DELETE CASCADE,
    name        VARCHAR(200) NOT NULL,
    phone       VARCHAR(15),
    role        VARCHAR(50) DEFAULT 'field_worker',
    daily_wage  DOUBLE PRECISION NOT NULL,
    join_date   DATE NOT NULL,
    is_active   BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE attendance_records (
    id          VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    date        DATE NOT NULL,
    status      VARCHAR(20) NOT NULL,
    marked_by   VARCHAR(36) NOT NULL REFERENCES users(id),
    notes       VARCHAR(500),
    synced_at   TIMESTAMP,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(employee_id, date)
);

CREATE TABLE crop_seasons (
    id                    VARCHAR(36) PRIMARY KEY,
    farm_id               VARCHAR(36) NOT NULL REFERENCES farms(id),
    field_id              VARCHAR(36) NOT NULL REFERENCES fields(id),
    crop_type             VARCHAR(50) NOT NULL,
    sowing_date           DATE NOT NULL,
    expected_harvest_date DATE,
    notes                 VARCHAR(500),
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE field_activities (
    id              VARCHAR(36) PRIMARY KEY,
    crop_season_id  VARCHAR(36) NOT NULL REFERENCES crop_seasons(id) ON DELETE CASCADE,
    activity_type   VARCHAR(30) NOT NULL,
    date            DATE NOT NULL,
    notes           VARCHAR(500),
    quantity        DOUBLE PRECISION,
    cost            DOUBLE PRECISION,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE field_alarms (
    id              VARCHAR(36) PRIMARY KEY,
    farm_id         VARCHAR(36) NOT NULL REFERENCES farms(id),
    field_id        VARCHAR(36) NOT NULL REFERENCES fields(id),
    title           VARCHAR(200) NOT NULL,
    activity_type   VARCHAR(30) NOT NULL,
    scheduled_at    TIMESTAMP NOT NULL,
    recurrence_days INT,
    weather_condition VARCHAR(200),
    is_ai_suggested BOOLEAN DEFAULT FALSE,
    based_on_year   INT,
    notes           VARCHAR(500),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE weather_cache (
    id          VARCHAR(36) PRIMARY KEY,
    lat         DOUBLE PRECISION NOT NULL,
    lng         DOUBLE PRECISION NOT NULL,
    data_json   TEXT NOT NULL,
    fetched_at  TIMESTAMP NOT NULL
);

CREATE TABLE weather_history (
    id          VARCHAR(36) PRIMARY KEY,
    farm_id     VARCHAR(36) NOT NULL REFERENCES farms(id),
    date        DATE NOT NULL,
    min_temp    DOUBLE PRECISION,
    max_temp    DOUBLE PRECISION,
    rainfall_mm DOUBLE PRECISION,
    humidity    INT,
    UNIQUE(farm_id, date)
);

CREATE TABLE weather_alert_configs (
    id                      VARCHAR(36) PRIMARY KEY,
    farm_id                 VARCHAR(36) NOT NULL UNIQUE REFERENCES farms(id),
    rain_alert_mm           DOUBLE PRECISION DEFAULT 5.0,
    heat_alert_celsius      DOUBLE PRECISION DEFAULT 40.0,
    cold_alert_celsius      DOUBLE PRECISION DEFAULT 5.0,
    wind_alert_kmh          DOUBLE PRECISION DEFAULT 30.0,
    enable_pesticide_warning BOOLEAN DEFAULT TRUE
);

CREATE TABLE disease_diagnoses (
    id            VARCHAR(36) PRIMARY KEY,
    farm_id       VARCHAR(36) NOT NULL REFERENCES farms(id),
    field_id      VARCHAR(36) REFERENCES fields(id),
    crop_type     VARCHAR(50),
    image_url     VARCHAR(500),
    disease_name  VARCHAR(200),
    confidence    DOUBLE PRECISION,
    severity      VARCHAR(20),
    treatments_json TEXT,
    diagnosed_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE farm_expenses (
    id              VARCHAR(36) PRIMARY KEY,
    farm_id         VARCHAR(36) NOT NULL REFERENCES farms(id),
    crop_season_id  VARCHAR(36) REFERENCES crop_seasons(id),
    date            DATE NOT NULL,
    category        VARCHAR(30) NOT NULL,
    description     VARCHAR(500),
    amount_rs       DOUBLE PRECISION NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE farm_income (
    id              VARCHAR(36) PRIMARY KEY,
    farm_id         VARCHAR(36) NOT NULL REFERENCES farms(id),
    crop_season_id  VARCHAR(36) REFERENCES crop_seasons(id),
    date            DATE NOT NULL,
    crop_type       VARCHAR(50),
    quantity_kg     DOUBLE PRECISION,
    price_per_kg_rs DOUBLE PRECISION,
    amount_rs       DOUBLE PRECISION NOT NULL,
    buyer           VARCHAR(200),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE pesticides (
    id                  VARCHAR(36) PRIMARY KEY,
    name                VARCHAR(200) NOT NULL,
    active_ingredient   VARCHAR(200),
    type                VARCHAR(30),
    crops_json          TEXT,
    concentration_json  TEXT,
    phi_days            INT,
    rei_hours           INT,
    safety_notes        TEXT
);
