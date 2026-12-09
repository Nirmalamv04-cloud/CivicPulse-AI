-- Reference data: default civic departments. The codes are the contract with the AI service
-- (its "department_code" response field must be one of these, or a code created later by an admin).
INSERT INTO departments (name, code, description, active, created_at, updated_at, created_by, updated_by) VALUES
 ('Roads and Infrastructure', 'ROADS',        'Road damage, potholes and pavements',           TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('Solid Waste Management',   'WASTE',        'Garbage collection and disposal',               TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('Water Supply',             'WATER',        'Water supply disruption and leakage',           TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('Drainage and Sewerage',    'DRAINAGE',     'Blocked drains, sewer overflow and flooding',   TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('Street Lighting',          'STREETLIGHT',  'Broken or non-functional streetlights',         TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('Public Sanitation',        'SANITATION',   'Public toilets, sanitation and hygiene',        TRUE, NOW(6), NOW(6), 'system', 'system'),
 ('General Administration',   'GENERAL',      'Complaints that fit no other department',       TRUE, NOW(6), NOW(6), 'system', 'system');
