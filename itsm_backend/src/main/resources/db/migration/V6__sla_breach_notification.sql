-- When the SLA breach e-mail was sent for a ticket; NULL means not notified yet.
ALTER TABLE tickets ADD COLUMN sla_breach_notified_at TIMESTAMP;
