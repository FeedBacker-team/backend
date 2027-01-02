-- 이의제기를 피드백 컬럼에서 별도 테이블로 분리한다 (피드백당 1건)
CREATE TABLE objections (
    objection_id UUID PRIMARY KEY,
    feedback_id  UUID         NOT NULL,
    type         VARCHAR(50)  NOT NULL,
    reason       TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    result_note  TEXT,
    processed_by UUID,                  -- 처리한 어드민 (시스템 처리면 NULL, 기록용이라 FK 없음)
    processed_at TIMESTAMP(6),
    created_at   TIMESTAMP(6),
    updated_at   TIMESTAMP(6),
    CONSTRAINT uk_objection_feedback UNIQUE (feedback_id),
    CONSTRAINT fk_objections_feedback FOREIGN KEY (feedback_id) REFERENCES feedbacks (feedback_id) ON DELETE CASCADE
);

CREATE INDEX idx_objection_status_created ON objections (status, created_at);

-- 기존 이의제기 이관
-- 피드백 상태 → 이의제기 상태: OBJECTED=대기, OBJECTION_ACCEPTED=인용, OBJECTION_REJECTED=기각,
-- 사유가 있는데 REJECTED면 테스터 탈퇴로 취소된 건이다
-- 신청 시각은 남아 있지 않아 피드백의 마지막 수정 시각으로 대신한다
INSERT INTO objections (objection_id, feedback_id, type, reason, status, result_note, processed_at, created_at, updated_at)
SELECT gen_random_uuid(),
       f.feedback_id,
       COALESCE(f.object_type, 'OTHER'),
       f.object_reason,
       CASE f.status
           WHEN 'OBJECTED' THEN 'PENDING'
           WHEN 'OBJECTION_ACCEPTED' THEN 'ACCEPTED'
           WHEN 'OBJECTION_REJECTED' THEN 'REJECTED'
           ELSE 'CANCELED'
       END,
       f.object_result,
       CASE WHEN f.status = 'OBJECTED' THEN NULL ELSE f.updated_at END,
       f.updated_at,
       f.updated_at
FROM feedbacks f
WHERE f.object_reason IS NOT NULL;

ALTER TABLE feedbacks
    DROP COLUMN object_type,
    DROP COLUMN object_reason,
    DROP COLUMN object_result;
