package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.service.FeedbackRewardService;
import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.feedbackpost.domain.FeedbackPost;
import com.feedbacker.feedbackpost.service.FeedbackPostService;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 어드민 인용: 거절을 번복하고 플랫폼이 테스터에게 보상을 지급한다 */
@Component
@RequiredArgsConstructor
public class AcceptObjectionUseCase {

    private final ObjectionReader objectionReader;
    private final FeedbackReader feedbackReader;
    private final FeedbackPostService feedbackPostService;
    private final FeedbackRewardService feedbackRewardService;

    public void acceptObjection(UUID adminId, UUID objectionId, String note) {
        Objection objection = objectionReader.getObjection(objectionId);
        objection.accept(adminId, note);
        acceptFeedback(objection.getFeedbackId());
    }

    /** '이의제기' 피드백을 인용 처리하고 테스터에게 보상을 지급한다 */
    private void acceptFeedback(UUID feedbackId) {
        // 락 순서: 모집글 -> 피드백 (다른 정산 흐름과 동일)
        UUID feedbackPostId = feedbackReader.getFeedbackPostId(feedbackId);
        FeedbackPost feedbackPost = feedbackPostService.getFeedbackPostIncludingDeletedForUpdate(feedbackPostId);
        Feedback feedback = feedbackReader.getFeedbackForUpdate(feedbackId);
        feedback.acceptObjection(feedbackPost.getRewardAcorn());
        feedbackRewardService.payReward(feedback, feedbackPost);
    }
}
