INSERT INTO users (username, employee_number, full_name, email, phone, password_hash, is_active)
VALUES
    ('admin.kodaticket', 'EMP-0001', 'System Admin', 'admin@kodaticket.local', '081100000001', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('spv.itsupport', 'EMP-0002', 'Budi Santoso', 'budi.spv@kodaticket.local', '081100000002', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('spv.network', 'EMP-0003', 'Siti Rahmawati', 'siti.spv@kodaticket.local', '081100000003', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('agent.andi', 'EMP-0004', 'Andi Pratama', 'andi.agent@kodaticket.local', '081100000004', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('agent.dewi', 'EMP-0005', 'Dewi Lestari', 'dewi.agent@kodaticket.local', '081100000005', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('req.rizal', 'EMP-0006', 'Rizal Kadamong', 'rizal.req@kodaticket.local', '081100000006', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE),
    ('req.nadia', 'EMP-0007', 'Nadia Putri', 'nadia.req@kodaticket.local', '081100000007', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON (
    (u.username = 'admin.kodaticket' AND r.code = 'ADMIN') OR
    (u.username IN ('spv.itsupport', 'spv.network') AND r.code = 'SUPERVISOR') OR
    (u.username IN ('agent.andi', 'agent.dewi') AND r.code = 'AGENT') OR
    (u.username IN ('req.rizal', 'req.nadia') AND r.code = 'REQUESTER')
)
ON CONFLICT (user_id, role_id) DO NOTHING;