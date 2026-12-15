CREATE TABLE file_metadata (
    id UUID NOT NULL,
    ticket_id BIGINT NOT NULL,
    original_filename TEXT NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_file_metadata
        PRIMARY KEY (id),

    CONSTRAINT fk_file_metadata_tickets
        FOREIGN KEY (ticket_id)
        REFERENCES tickets (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_file_metadata_size
        CHECK (file_size > 0)
);

CREATE INDEX idx_file_metadata_ticket_id
    ON file_metadata (ticket_id);