ALTER TABLE refund
    ADD COLUMN idempotency_key VARCHAR(100),
    ADD COLUMN gateway_response JSONB;

CREATE UNIQUE INDEX uq_refund_idempotency_key
    ON refund (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

ALTER TABLE refund DROP CONSTRAINT ck_refund_status;
ALTER TABLE refund ADD CONSTRAINT ck_refund_status
    CHECK (status IN ('REQUESTED', 'APPROVED', 'COMPLETED', 'REJECTED', 'PROCESSING', 'FAILED'));
