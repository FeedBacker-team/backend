package com.feedbacker.feedback.objection.in.web.dto;

import jakarta.validation.constraints.Size;

/** 어드민 검토 사유. 인용은 선택, 기각은 필수 (도메인에서 검증) */
public record ObjectionReviewRequest(
        @Size(max = 1000, message = "처리 사유는 1000자 이하로 입력해주세요.")
        String note
) {
}
