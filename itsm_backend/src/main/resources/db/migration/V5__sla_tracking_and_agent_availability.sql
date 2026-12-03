-- When a ticket reached RESOLVED; used for SLA compliance and resolution time.
-- Tickets resolved before this migration keep NULL (unknown).
ALTER TABLE tickets ADD COLUMN resolved_at TIMESTAMP;

-- Ticket descriptions were limited to 255 characters
ALTER TABLE tickets ALTER COLUMN description TYPE TEXT;

-- Agents can mark themselves as unavailable; only available agents take tickets
ALTER TABLE users ADD COLUMN available BOOLEAN NOT NULL DEFAULT TRUE;
