package com.feedbacker.feedback.objection.app.facade;

import com.feedbacker.feedback.objection.app.dto.ObjectionDetail;
import com.feedbacker.feedback.objection.app.dto.PageResult;
import com.feedbacker.feedback.objection.app.usecase.AcceptObjectionUseCase;
import com.feedbacker.feedback.objection.app.usecase.GetObjectionDetailUseCase;
import com.feedbacker.feedback.objection.app.usecase.GetObjectionsUseCase;
import com.feedbacker.feedback.objection.app.usecase.RejectObjectionUseCase;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** 어드민 이의제기 조회·검토. 트랜잭션 경계 */
@Service
@RequiredArgsConstructor
public class AdminObjectionFacade {

    private final GetObjectionsUseCase getObjectionsUseCase;
    private final GetObjectionDetailUseCase getObjectionDetailUseCase;
    private final AcceptObjectionUseCase acceptObjectionUseCase;
    private final RejectObjectionUseCase rejectObjectionUseCase;

    @Transactional(readOnly = true)
    public PageResult<Objection> getObjections(ObjectionStatus status, int page, int size) {
        return getObjectionsUseCase.getObjections(status, page, size);
    }

    @Transactional(readOnly = true)
    public ObjectionDetail getObjectionDetail(UUID objectionId) {
        return getObjectionDetailUseCase.getObjectionDetail(objectionId);
    }

    @Transactional
    public void accept(UUID adminId, UUID objectionId, String note) {
        acceptObjectionUseCase.acceptObjection(adminId, objectionId, note);
    }

    @Transactional
    public void reject(UUID adminId, UUID objectionId, String note) {
        rejectObjectionUseCase.rejectObjection(adminId, objectionId, note);
    }
}
