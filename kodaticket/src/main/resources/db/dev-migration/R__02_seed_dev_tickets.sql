INSERT INTO tickets (
    category_id,
    ticket_number,
    title,
    description,
    reporter_name,
    priority,
    status,
    created_at
) VALUES
    (
        (SELECT id FROM categories WHERE name = 'IT & Hardware'),
        'TKT-2026-001',
        'Laptop tidak bisa menyala',
        'Lampu indikator charger menyala tapi layar tetap hitam saat tombol power ditekan.',
        'Budi Santoso',
        'HIGH',
        'OPEN',
        NOW() - INTERVAL '2 days'
    ),
    (
        (SELECT id FROM categories WHERE name = 'Network & Internet'),
        'TKT-2026-002',
        'Koneksi VPN sering terputus',
        'Setiap 15 menit koneksi VPN selalu disconnect saat akses server staging.',
        'Siti Aminah',
        'MEDIUM',
        'IN_PROGRESS',
        NOW() - INTERVAL '1 day'
    ),
    (
        (SELECT id FROM categories WHERE name = 'Software & Aplikasi'),
        'TKT-2026-003',
        'Error 500 saat cetak invoice',
        'Muncul pesan Internal Server Error ketika klik tombol Export PDF di modul keuangan.',
        'Andi Wijaya',
        'HIGH',
        'OPEN',
        NOW() - INTERVAL '5 hours'
    )
ON CONFLICT (ticket_number) DO NOTHING;