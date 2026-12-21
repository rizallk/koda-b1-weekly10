CREATE DATABASE kodadesk;

-- DROP DATABASE IF EXISTS kodadesk WITH (FORCE);

-- UPDATE users
-- SET password_hash = '$argon2id$v=19$m=16384,t=2,p=1$ph6RFLVQPmi96tVGYxTyHw$3Mub8MbsSHHjDj7CuLm0SHshPqYiyg9LkdepuMMXWFE'
-- WHERE username IN (
--     'admin.kodadesk', 'spv.itsupport', 'spv.network',
--     'agent.andi', 'agent.dewi', 'req.rizal', 'req.nadia'
-- );

select * from ticket_histories;
select * from categories;
select * from tickets;

insert into categories (support_team_id, code, name, description, is_active)
values (2, 'NETWORK2', 'Network & VPN', '2 Gangguan koneksi internet, LAN, Wi-Fi, dan akses VPN', FALSE);