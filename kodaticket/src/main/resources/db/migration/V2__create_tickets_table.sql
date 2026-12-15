CREATE TABLE tickets (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    category_id BIGINT NOT NULL,
    ticket_number VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    reporter_name VARCHAR(60) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    CONSTRAINT pk_tickets_category_id FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE INDEX idx_tickets_category_id ON tickets (category_id);
