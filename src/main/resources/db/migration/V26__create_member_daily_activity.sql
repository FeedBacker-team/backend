-- 회원의 하루 활동 기록 (회원 × 날짜 × 플랫폼당 1행). DAU·MAU·리텐션 계산에 사용한다
-- 탈퇴해도 과거 통계가 유지되도록 일부러 FK를 두지 않는다
CREATE TABLE member_daily_activity (
    activity_date DATE        NOT NULL, -- KST 기준
    member_id     UUID        NOT NULL,
    platform      VARCHAR(10) NOT NULL,
    PRIMARY KEY (activity_date, member_id, platform)
);

CREATE INDEX idx_member_daily_activity_member ON member_daily_activity (member_id, activity_date);
