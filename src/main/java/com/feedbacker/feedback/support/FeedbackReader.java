package com.feedbacker.feedback.support;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.exception.FeedbackErrorCode;
import com.feedbacker.feedback.repository.FeedbackRepository;
import com.feedbacker.feedbackpost.exception.FeedbackPostErrorCode;
import com.feedbacker.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 피드백 공용 조회. 다른 기능(이의제기 등)이 FeedbackRepository를 직접 쓰지 않고 이곳을 거친다.
 * 트랜잭션은 호출하는 쪽에서 연다
 */
@Component
@RequiredArgsConstructor
public class FeedbackReader {

    private final FeedbackRepository feedbackRepository;

    public Feedback getFeedback(UUID feedbackId) {
        return feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new BusinessException(FeedbackErrorCode.FEEDBACK_NOT_FOUND));
    }

    public Feedback getFeedbackForUpdate(UUID feedbackId) {
        return feedbackRepository.findByIdForUpdate(feedbackId)
                .orElseThrow(() -> new BusinessException(FeedbackErrorCode.FEEDBACK_NOT_FOUND));
    }

    public UUID getFeedbackPostId(UUID feedbackId) {
        return feedbackRepository.findFeedbackPostIdById(feedbackId)
                .orElseThrow(() -> new BusinessException(FeedbackPostErrorCode.FEEDBACK_POST_NOT_FOUND));
    }
}
