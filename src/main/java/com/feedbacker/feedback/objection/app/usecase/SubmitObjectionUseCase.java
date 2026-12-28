package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionErrorCode;
import com.feedbacker.feedback.objection.domain.ObjectionType;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import com.feedbacker.feedback.objection.out.persistence.ObjectionRepository;
import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 테스터의 이의제기 신청 */
@Component
@RequiredArgsConstructor
public class SubmitObjectionUseCase {

    private final ObjectionRepository objectionRepository;
    private final ObjectionReader objectionReader;
    private final FeedbackReader feedbackReader;

    /** @return 생성된 이의제기 id */
    public UUID submitObjection(UUID memberId, UUID feedbackId, ObjectionType type, String reason) {
        // 이의제기 생성 (+생성 검증)
        Objection objection = Objection.submit(feedbackId, type, reason);

        // 피드백에 이의제기 표시
        Feedback feedback = feedbackReader.getFeedbackForUpdate(feedbackId);
        if (!feedback.isTester(memberId)) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_ACCESS_DENIED);
        }
        feedback.markObjected();

        // 이미 이의제기가 생성되었는지 검증
        if (objectionRepository.existsByFeedbackId(feedbackId)) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_ALREADY_SUBMITTED);
        }

        // TODO("이후 어드민에 이의제기 신청 알림 추가할 예정")

        return objectionRepository.save(objection).getId();
    }
}
