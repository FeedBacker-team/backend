ALTER TABLE member
    ADD COLUMN last_activity_at TIMESTAMPTZ --마지막 피드백 제출 또는 검수 시각
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN last_decay_at TIMESTAMPTZ;

CREATE INDEX idx_member_humidity_decay
    ON member (last_activity_at, last_decay_at) --마지막 미활동 감점 시각
    WHERE humidity > 30.00;