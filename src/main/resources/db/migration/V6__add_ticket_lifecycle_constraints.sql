ALTER TABLE tickets
    ADD CONSTRAINT chk_tickets_resolved_at CHECK (
        status NOT IN ('RESOLVED', 'CLOSED') OR resolved_at IS NOT NULL
    ),
    ADD CONSTRAINT chk_tickets_closed_at CHECK (
        status <> 'CLOSED' OR closed_at IS NOT NULL
    ),
    ADD CONSTRAINT chk_tickets_cancelled CHECK (
        status <> 'CANCELLED' OR (
            cancelled_at IS NOT NULL
            AND cancellation_reason IS NOT NULL
            AND BTRIM(cancellation_reason) <> ''
        )
    );