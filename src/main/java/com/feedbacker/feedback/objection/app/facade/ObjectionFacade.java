package com.feedbacker.feedback.objection.app.facade;

import com.feedbacker.feedback.objection.app.usecase.GetMyObjectionUseCase;
import com.feedbacker.feedback.objection.app.usecase.SubmitObjectionUseCase;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** 테스터 이의제기 신청·조회. 트랜잭션 경계 */
@Service
@RequiredArgsConstructor
public class ObjectionFacade {

    private final SubmitObjectionUseCase submitObjectionUseCase;
    private final GetMyObjectionUseCase getMyObjectionUseCase;

    @Transactional
    public UUID submit(UUID memberId, UUID feedbackId, ObjectionType type, String reason) {
        return submitObjectionUseCase.submitObjection(memberId, feedbackId, type, reason);
    }

    @Transactional(readOnly = true)
    public Objection getMine(UUID memberId, UUID feedbackId) {
        return getMyObjectionUseCase.getObjection(memberId, feedbackId);
    }
}
