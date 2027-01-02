package com.feedbacker.feedback.objection.in.web.dto;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.domain.ObjectionType;

import java.time.LocalDateTime;
import java.util.UUID;

/** 테스터에게 보여주는 이의제기 정보 */
public record ObjectionResponse(
        UUID objectionId,
        UUID feedbackId,
        ObjectionType type,
        String reason,
        ObjectionStatus status,
        String resultNote,
        LocalDateTime createdAt,
        LocalDateTime processedAt
) {
    public static ObjectionResponse from(Objection objection) {
        return new ObjectionResponse(
                objection.getId(),
                objection.getFeedbackId(),
                objection.getType(),
                objection.getReason(),
                objection.getStatus(),
                objection.getResultNote(),
                objection.getCreatedAt(),
                objection.getProcessedAt()
        );
    }
}
