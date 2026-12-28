package com.feedbacker.feedback.objection.domain;

/** 이의제기 처리 상태 */
public enum ObjectionStatus {
    PENDING,    // 어드민 검토 대기
    ACCEPTED,   // 인용 (거절 번복, 플랫폼이 보상 지급)
    REJECTED,   // 기각 (거절 확정)
    CANCELED    // 취소 (테스터 탈퇴)
}
