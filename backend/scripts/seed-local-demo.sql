-- Local test data for the farm linked to your test phone number.
-- Safe to re-run: it updates the farm and upserts fixed-id rows.
--
--   psql -h localhost -p 5431 -U agriflow -d agriflow \
--        -v phone="'+919999900000'" -f backend/scripts/seed-local-demo.sql
--
-- Gives the farm a real location (Kolar, Karnataka) so weather and mandi prices load,
-- plus two fields and current crop seasons (tomato, ragi) so disease-risk and
-- Sell-or-Hold have crops to work with.

\set ON_ERROR_STOP on
BEGIN;

CREATE TEMP TABLE _target ON COMMIT DROP AS
SELECT u.farm_id AS farm_id FROM users u WHERE u.phone = :phone AND u.farm_id IS NOT NULL;

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM _target) THEN
    RAISE EXCEPTION 'No user with that phone, or the user has no farm_id';
  END IF;
END $$;

UPDATE farms f
SET name = COALESCE(NULLIF(f.name, 'My Farm'), 'Demo Farm, Kolar'),
    location_lat = 13.1367, location_lng = 78.1292,
    total_acres = 3.5, state = 'Karnataka', district = 'Kolar'
FROM _target t WHERE f.id = t.farm_id;

INSERT INTO fields (id, farm_id, name, area_acres, soil_type)
SELECT 'demo-field-north', farm_id, 'North plot', 2.5, 'RED' FROM _target
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, area_acres = EXCLUDED.area_acres;

INSERT INTO fields (id, farm_id, name, area_acres, soil_type)
SELECT 'demo-field-river', farm_id, 'River side', 1.0, 'ALLUVIAL' FROM _target
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, area_acres = EXCLUDED.area_acres;

INSERT INTO crop_seasons (id, farm_id, field_id, crop_type, sowing_date, expected_harvest_date, notes)
SELECT 'demo-season-tomato', farm_id, 'demo-field-north', 'TOMATO',
       CURRENT_DATE - 60, CURRENT_DATE + 20, 'Seeded for local testing' FROM _target
ON CONFLICT (id) DO UPDATE SET sowing_date = EXCLUDED.sowing_date, expected_harvest_date = EXCLUDED.expected_harvest_date;

INSERT INTO crop_seasons (id, farm_id, field_id, crop_type, sowing_date, expected_harvest_date, notes)
SELECT 'demo-season-ragi', farm_id, 'demo-field-river', 'RAGI',
       CURRENT_DATE - 45, CURRENT_DATE + 60, 'Seeded for local testing' FROM _target
ON CONFLICT (id) DO UPDATE SET sowing_date = EXCLUDED.sowing_date, expected_harvest_date = EXCLUDED.expected_harvest_date;

COMMIT;

SELECT f.name, f.state, f.district,
       (SELECT count(*) FROM fields WHERE farm_id = f.id) AS fields,
       (SELECT string_agg(crop_type, ', ') FROM crop_seasons WHERE farm_id = f.id) AS crops
FROM farms f JOIN users u ON u.farm_id = f.id WHERE u.phone = :phone;
