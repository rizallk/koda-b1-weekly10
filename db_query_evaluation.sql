-- Jalankan pada database PostgreSQL lokal (profile dev) setelah aplikasi berjalan, lalu tempel hasilnya ke bagian Database Query Evaluation di README.md

EXPLAIN (ANALYZE, BUFFERS)
SELECT t.id, t.ticket_number, t.title, t.status, t.priority, t.created_at,
       r.username, c.name, st.name, a.username
FROM tickets t
JOIN users r ON r.id = t.requester_id
JOIN categories c ON c.id = t.category_id
JOIN support_teams st ON st.id = t.support_team_id
LEFT JOIN users a ON a.id = t.assignee_id
WHERE t.support_team_id = 1 AND t.status = 'OPEN'
ORDER BY t.created_at DESC
LIMIT 10;

EXPLAIN (ANALYZE, BUFFERS)
SELECT status, COUNT(id)
FROM tickets
WHERE support_team_id IN (1, 2)
GROUP BY status;