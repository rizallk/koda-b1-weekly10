INSERT INTO categories (name, description) VALUES
    ('IT & Hardware', 'Kendala terkait perangkat keras komputer, printer, dan periferal lainnya'),
    ('Network & Internet', 'Gangguan koneksi Wi-Fi, LAN, VPN, dan akses jaringan internal'),
    ('Software & Aplikasi', 'Error pada aplikasi internal, instalasi software, dan pembaruan sistem'),
    ('Akun & Akses', 'Permintaan reset password, pembuatan akun baru, dan hak akses sistem'),
    ('Fasilitas Kantor', 'Keluhan terkait AC, kelistrikan, ruang rapat, dan kebersihan')
ON CONFLICT (name) DO UPDATE SET
    description = EXCLUDED.description;

