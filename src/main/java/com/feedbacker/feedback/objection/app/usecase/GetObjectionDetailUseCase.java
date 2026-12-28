package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.app.dto.ObjectionDetail;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 어드민 이의제기 상세 */
@Component
@RequiredArgsConstructor
public class GetObjectionDetailUseCase {

    private final ObjectionReader objectionReader;
    private final FeedbackReader feedbackReader;

    public ObjectionDetail getObjectionDetail(UUID objectionId) {
        Objection objection = objectionReader.getObjection(objectionId);
        Feedback feedback = feedbackReader.getFeedback(objection.getFeedbackId());
        return ObjectionDetail.of(objection, feedback);
    }
}
