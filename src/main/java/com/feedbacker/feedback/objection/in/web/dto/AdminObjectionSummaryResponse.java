package com.feedbacker.feedback.objection.in.web.dto;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.domain.ObjectionType;

import java.time.LocalDateTime;
import java.util.UUID;

/** 어드민 목록 항목. 피드백 정보는 상세(AdminObjectionDetailResponse)에서 본다 */
public record AdminObjectionSummaryResponse(
        UUID objectionId,
        UUID feedbackId,
        ObjectionType type,
        ObjectionStatus status,
        LocalDateTime createdAt,
        LocalDateTime processedAt
) {
    public static AdminObjectionSummaryResponse from(Objection objection) {
        return new AdminObjectionSummaryResponse(
                objection.getId(),
                objection.getFeedbackId(),
                objection.getType(),
                objection.getStatus(),
                objection.getCreatedAt(),
                objection.getProcessedAt()
        );
    }
}
