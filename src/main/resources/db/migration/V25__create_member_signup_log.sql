-- 가입·탈퇴 통계용 기록 (회원당 1행)
-- 탈퇴하면 member 행이 물리 삭제되므로, 과거 통계가 유지되도록 일부러 FK를 두지 않는다
CREATE TABLE member_signup_log (
    member_id       UUID PRIMARY KEY,
    signup_date     DATE        NOT NULL, -- KST 기준
    withdrawn_date  DATE,                 -- KST 기준, 탈퇴하지 않았으면 null
    provider        VARCHAR(20) NOT NULL,
    signup_platform VARCHAR(10) NOT NULL
);

CREATE INDEX idx_member_signup_log_signup_date ON member_signup_log (signup_date);
CREATE INDEX idx_member_signup_log_withdrawn_date ON member_signup_log (withdrawn_date);

-- 기존 회원 채우기. created_at은 UTC로 저장되므로(hibernate.jdbc.time_zone) KST 날짜로 변환한다
-- 이 기능 이전에는 앱이 없었으므로 플랫폼은 모두 WEB
INSERT INTO member_signup_log (member_id, signup_date, provider, signup_platform)
SELECT id, (created_at AT TIME ZONE 'UTC' AT TIME ZONE 'Asia/Seoul')::date, provider, 'WEB'
FROM member;
