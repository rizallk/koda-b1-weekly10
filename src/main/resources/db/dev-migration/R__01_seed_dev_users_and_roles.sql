INSERT INTO users (username, employee_number, full_name, email, phone, password_hash, is_active)
VALUES
    ('admin.kodadesk', 'EMP-0001', 'System Admin', 'admin@kodadesk.local', '081100000001', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('spv.itsupport', 'EMP-0002', 'Budi Santoso', 'budi.spv@kodadesk.local', '081100000002', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('spv.network', 'EMP-0003', 'Siti Rahmawati', 'siti.spv@kodadesk.local', '081100000003', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('agent.andi', 'EMP-0004', 'Andi Pratama', 'andi.agent@kodadesk.local', '081100000004', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('agent.dewi', 'EMP-0005', 'Dewi Lestari', 'dewi.agent@kodadesk.local', '081100000005', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('req.rizal', 'EMP-0006', 'Rizal Kadamong', 'rizal.req@kodadesk.local', '081100000006', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE),
    ('req.nadia', 'EMP-0007', 'Nadia Putri', 'nadia.req@kodadesk.local', '081100000007', '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON (
    (u.username = 'admin.kodadesk' AND r.code = 'ADMIN') OR
    (u.username IN ('spv.itsupport', 'spv.network') AND r.code = 'SUPERVISOR') OR
    (u.username IN ('agent.andi', 'agent.dewi') AND r.code = 'AGENT') OR
    (u.username IN ('req.rizal', 'req.nadia') AND r.code = 'REQUESTER')
)
ON CONFLICT (user_id, role_id) DO NOTHING;