-- Common pesticides used in Indian agriculture
INSERT INTO pesticides (id, name, active_ingredient, type, crops_json, concentration_json, phi_days, rei_hours, safety_notes) VALUES
-- Fungicides
('p001', 'Mancozeb 75% WP', 'Mancozeb', 'FUNGICIDE', '["wheat","rice","potato","tomato","grape","onion","chilli","maize","groundnut","sugarcane"]', '{"mlPerLiter": 2.5}', 15, 24, 'Wear protective clothing. Do not apply near water sources. Spray at 10-day intervals.'),
('p002', 'Carbendazim 50% WP', 'Carbendazim', 'FUNGICIDE', '["rice","wheat","groundnut","soybean","pea","lentil","chickpea","mango","grape"]', '{"mlPerLiter": 1.0}', 10, 12, 'Systemic fungicide. Effective against powdery mildew, leaf spot, and anthracnose.'),
('p003', 'Copper Oxychloride 50% WP', 'Copper Oxychloride', 'FUNGICIDE', '["potato","tomato","grape","chilli","onion","coffee","tea","citrus","pomegranate"]', '{"mlPerLiter": 3.0}', 14, 24, 'Contact fungicide. Do not mix with alkaline products. Good for downy mildew and blights.'),
('p004', 'Hexaconazole 5% EC', 'Hexaconazole', 'FUNGICIDE', '["rice","wheat","groundnut","mango","grape","chilli","onion"]', '{"mlPerLiter": 2.0}', 21, 12, 'Systemic triazole fungicide. Effective against sheath blight, rust, and powdery mildew.'),
('p005', 'Trichoderma viride', 'Trichoderma viride', 'BIO_PESTICIDE', '["rice","wheat","tomato","potato","chilli","cotton","sugarcane","maize","groundnut","soybean"]', '{"gPerLiter": 5.0}', 0, 0, 'Bio-fungicide. Safe for organic farming. Apply as soil drench or seed treatment. No waiting period.'),

-- Insecticides
('p006', 'Imidacloprid 17.8% SL', 'Imidacloprid', 'INSECTICIDE', '["rice","cotton","sugarcane","okra","chilli","tomato","brinjal","wheat","mustard"]', '{"mlPerLiter": 0.3}', 14, 12, 'Systemic neonicotinoid. Effective against aphids, whiteflies, thrips, and brown plant hopper. Toxic to bees.'),
('p007', 'Chlorpyrifos 20% EC', 'Chlorpyrifos', 'INSECTICIDE', '["rice","wheat","cotton","sugarcane","groundnut","maize","cabbage","cauliflower","potato"]', '{"mlPerLiter": 2.5}', 15, 24, 'Broad-spectrum organophosphate. For soil insects, stem borers, and caterpillars. Toxic — use with care.'),
('p008', 'Neem Oil (Azadirachtin 0.15%)', 'Azadirachtin', 'BIO_PESTICIDE', '["rice","wheat","tomato","potato","chilli","cotton","brinjal","okra","cabbage","cauliflower","mango","grape","banana"]', '{"mlPerLiter": 5.0}', 0, 0, 'Organic insecticide. Works as antifeedant and growth regulator. Safe for beneficial insects when used correctly.'),
('p009', 'Cypermethrin 25% EC', 'Cypermethrin', 'INSECTICIDE', '["cotton","rice","wheat","chickpea","pigeon_pea","mustard","sugarcane","tomato","brinjal","chilli"]', '{"mlPerLiter": 0.5}', 7, 12, 'Synthetic pyrethroid. Fast knockdown of caterpillars, pod borers, and fruit borers. Toxic to fish.'),
('p010', 'Beauveria bassiana', 'Beauveria bassiana', 'BIO_PESTICIDE', '["rice","cotton","tomato","chilli","brinjal","sugarcane","coffee","tea","coconut"]', '{"gPerLiter": 5.0}', 0, 0, 'Bio-insecticide fungus. Effective against whiteflies, aphids, and stem borers. Safe for organic farming.'),

-- Herbicides
('p011', '2,4-D Amine Salt 58% SL', '2,4-D', 'HERBICIDE', '["rice","wheat","sugarcane","maize"]', '{"mlPerLiter": 2.5}', 30, 48, 'Selective post-emergence herbicide for broadleaf weeds. Do not spray on windy days — can drift to sensitive crops.'),
('p012', 'Glyphosate 41% SL', 'Glyphosate', 'HERBICIDE', '["tea","rubber","coconut","non_crop_areas"]', '{"mlPerLiter": 10.0}', 30, 12, 'Non-selective systemic herbicide. Kills all green plants. Use only as directed spray, not broadcast.');
