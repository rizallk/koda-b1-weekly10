INSERT INTO support_teams (code, name, description, is_active)
VALUES
    ('IT_SUPPORT', 'IT Support', 'Tim dukungan perangkat keras, sistem operasi, dan aplikasi perkantoran', TRUE),
    ('NETWORK_INFRA', 'Network & Infrastructure', 'Tim pengelolaan jaringan, VPN, Wi-Fi, dan server internal', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO support_team_members (support_team_id, user_id, member_role, is_active)
SELECT st.id, u.id, m.member_role, TRUE
FROM (
    VALUES
        ('IT_SUPPORT', 'spv.itsupport', 'SUPERVISOR'),
        ('IT_SUPPORT', 'agent.andi', 'AGENT'),
        ('NETWORK_INFRA', 'spv.network', 'SUPERVISOR'),
        ('NETWORK_INFRA', 'agent.dewi', 'AGENT')
) AS m(team_code, username, member_role)
JOIN support_teams st ON st.code = m.team_code
JOIN users u ON u.username = m.username
ON CONFLICT (support_team_id, user_id) DO NOTHING;

INSERT INTO categories (support_team_id, code, name, description, is_active)
SELECT st.id, c.code, c.name, c.description, TRUE
FROM (
    VALUES
        ('IT_SUPPORT', 'HARDWARE', 'Hardware', 'Kendala laptop, monitor, printer, dan periferal kerja'),
        ('IT_SUPPORT', 'SOFTWARE', 'Software & Aplikasi', 'Instalasi, lisensi, dan gangguan aplikasi kerja'),
        ('NETWORK_INFRA', 'NETWORK', 'Network & VPN', 'Gangguan koneksi internet, LAN, Wi-Fi, dan akses VPN')
) AS c(team_code, code, name, description)
JOIN support_teams st ON st.code = c.team_code
ON CONFLICT (code) DO NOTHING;