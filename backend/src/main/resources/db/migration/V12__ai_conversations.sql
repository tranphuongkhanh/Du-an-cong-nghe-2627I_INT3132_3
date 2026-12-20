CREATE TABLE ai_conversation (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id),
    patient_profile_id BIGINT REFERENCES patient_profile(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ASK','RECOMMEND','EMERGENCY','INSUFFICIENT')),
    follow_up_count SMALLINT NOT NULL CHECK (follow_up_count BETWEEN 0 AND 3),
    specialty_id BIGINT REFERENCES specialty(id) ON DELETE SET NULL,
    specialty_name VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (id, account_id)
);
CREATE INDEX idx_ai_history ON ai_conversation(account_id, updated_at DESC, id DESC);

CREATE TABLE ai_message (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    request_id UUID NOT NULL,
    sequence_no SMALLINT NOT NULL CHECK (sequence_no BETWEEN 1 AND 8),
    role VARCHAR(12) NOT NULL CHECK (role IN ('user','assistant')),
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (conversation_id, account_id) REFERENCES ai_conversation(id, account_id) ON DELETE CASCADE,
    UNIQUE (conversation_id, sequence_no),
    UNIQUE (account_id, request_id, role)
);
