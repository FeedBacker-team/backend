package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.global.exception.BusinessException;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionErrorCode;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** 테스터 본인의 피드백에 대한 이의제기 조회 */
@Component
@RequiredArgsConstructor
public class GetMyObjectionUseCase {

    private final ObjectionReader objectionReader;
    private final FeedbackReader feedbackReader;

    public Objection getObjection(UUID memberId, UUID feedbackId) {
        // 피드백 작성자 본인인지 검증
        if (!feedbackReader.getFeedback(feedbackId).isTester(memberId)) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_ACCESS_DENIED);
        }

        // 이의제기 정보 찾아서 반환
        return objectionReader.getObjectionByFeedbackId(feedbackId);
    }
}
