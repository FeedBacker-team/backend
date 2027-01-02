package com.feedbacker.feedback.objection.in.web.dto;

import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.domain.ObjectionType;
import com.feedbacker.feedback.objection.app.dto.ObjectionDetail;

import java.time.LocalDateTime;
import java.util.UUID;

/** 어드민 이의제기 상세 응답 */
public record AdminObjectionDetailResponse(
        UUID objectionId,
        ObjectionType type,
        String reason,
        ObjectionStatus status,
        String resultNote,
        UUID processedBy,
        LocalDateTime createdAt,
        LocalDateTime processedAt,
        UUID feedbackId,
        UUID feedbackPostId,
        String feedbackPostTitle,
        Integer rewardAcorn,
        UUID testerId,
        String testerNickname,
        String rejectType,
        String rejectDetail,
        LocalDateTime submitAt,
        LocalDateTime rejectedAt
) {
    public static AdminObjectionDetailResponse from(ObjectionDetail detail) {
        return new AdminObjectionDetailResponse(
                detail.objectionId(),
                detail.type(),
                detail.reason(),
                detail.status(),
                detail.resultNote(),
                detail.processedBy(),
                detail.createdAt(),
                detail.processedAt(),
                detail.feedbackId(),
                detail.feedbackPostId(),
                detail.feedbackPostTitle(),
                detail.rewardAcorn(),
                detail.testerId(),
                detail.testerNickname(),
                detail.rejectType(),
                detail.rejectDetail(),
                detail.submitAt(),
                detail.rejectedAt()
        );
    }
}
