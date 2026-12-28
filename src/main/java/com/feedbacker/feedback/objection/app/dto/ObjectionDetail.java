package com.feedbacker.feedback.objection.app.dto;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.domain.ObjectionType;
import com.feedbacker.feedbackpost.domain.FeedbackPost;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 어드민 이의제기 상세: 이의제기 + 판단 근거가 되는 피드백 정보.
 * 트랜잭션 안에서 만들어서, 응답 변환 때 지연 로딩이 일어나지 않게 한다.
 * 모집글·테스터가 삭제됐으면 id는 null, 이름은 대체 문구가 들어간다
 */
public record ObjectionDetail(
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
    public static ObjectionDetail of(Objection objection, Feedback feedback) {
        FeedbackPost feedbackPost = feedback.getFeedbackPost();
        return new ObjectionDetail(
                objection.getId(),
                objection.getType(),
                objection.getReason(),
                objection.getStatus(),
                objection.getResultNote(),
                objection.getProcessedBy(),
                objection.getCreatedAt(),
                objection.getProcessedAt(),
                feedback.getId(),
                feedback.getFeedbackPostId(),
                feedbackPost != null ? feedbackPost.getTitle() : Feedback.DELETED_FEEDBACK_POST_TITLE,
                feedbackPost != null ? feedbackPost.getRewardAcorn() : null,
                feedback.getTesterId(),
                feedback.getTesterNickname(),
                feedback.getRejectType() != null ? feedback.getRejectType().name() : null,
                feedback.getRejectDetail(),
                feedback.getSubmitAt(),
                feedback.getResponseAt()
        );
    }
}
