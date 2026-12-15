INSERT INTO tickets (
    ticket_number, requester_id, category_id, support_team_id, assignee_id,
    title, description, ticket_type, priority, status, version
)
SELECT
    'TKT-2026-0001',
    req.id,
    cat.id,
    cat.support_team_id,
    NULL,
    'Laptop tidak dapat terhubung ke docking monitor',
    'Port USB-C pada laptop kerja tidak mendeteksi monitor eksternal sejak pagi ini.',
    'INCIDENT',
    'HIGH',
    'OPEN',
    0
FROM users req
JOIN categories cat ON cat.code = 'HARDWARE'
WHERE req.username = 'req.rizal'
ON CONFLICT (ticket_number) DO NOTHING;

INSERT INTO ticket_histories (ticket_id, actor_id, action, old_values, new_values, description)
SELECT
    t.id,
    t.requester_id,
    'CREATED',
    NULL,
    jsonb_build_object(
        'ticketNumber', t.ticket_number,
        'status', t.status,
        'supportTeamId', t.support_team_id
    ),
    'Tiket dibuat dan diarahkan otomatis ke IT Support'
FROM tickets t
WHERE t.ticket_number = 'TKT-2026-0001'
  AND NOT EXISTS (
      SELECT 1 FROM ticket_histories th WHERE th.ticket_id = t.id AND th.action = 'CREATED'
  );