package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 어드민 기각: 거절을 확정한다 */
@Component
@RequiredArgsConstructor
public class RejectObjectionUseCase {

    private final ObjectionReader objectionReader;
    private final FeedbackReader feedbackReader;

    public void rejectObjection(UUID adminId, UUID objectionId, String note) {
        Objection objection = objectionReader.getObjection(objectionId);
        objection.reject(adminId, note);

        Feedback feedback = feedbackReader.getFeedbackForUpdate(objection.getFeedbackId());
        feedback.rejectObjection();
    }
}
