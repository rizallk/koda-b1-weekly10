INSERT INTO roles (code, name, description)
VALUES
    ('REQUESTER', 'Requester', 'Pengguna internal yang dapat membuat dan memantau tiket miliknya sendiri'),
    ('AGENT', 'Support Agent', 'Petugas teknis yang menangani tiket yang ditugaskan kepadanya'),
    ('SUPERVISOR', 'Support Supervisor', 'Koordinator tim dukungan yang mengelola dan menugaskan tiket tim'),
    ('ADMIN', 'System Administrator', 'Administrator yang mengelola user, role, support team, dan kategori layanan')
ON CONFLICT (code) DO NOTHING;