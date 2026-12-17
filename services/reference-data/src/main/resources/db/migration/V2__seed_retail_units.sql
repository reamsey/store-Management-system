INSERT INTO units (id, code, name_en, name_km, base_unit_code, conversion_to_base, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('20000000-0000-0000-0000-000000000008', 'CAN', 'Can', 'កំប៉ុង', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000009', 'BOTTLE', 'Bottle', 'ដប', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000010', 'PACK', 'Pack', 'កញ្ចប់', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000011', 'BAG', 'Bag', 'ថង់', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000012', 'CUP', 'Cup', 'កែវ', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000013', 'DOZEN', 'Dozen', 'ឡូ', 'PCS', 12.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000014', 'TRAY', 'Tray', 'ថាស', 'PCS', 24.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000015', 'CARTON', 'Carton', 'កេសធំ', 'BOX', 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;
