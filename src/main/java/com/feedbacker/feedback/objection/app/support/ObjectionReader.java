package com.feedbacker.feedback.objection.app.support;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionErrorCode;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.out.persistence.ObjectionRepository;
import com.feedbacker.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * 이의제기 공용 조회. usecase는 ObjectionRepository를 조회용으로 직접 쓰지 않고 이곳을 거친다 (저장은 리포지토리).
 * 트랜잭션은 호출하는 쪽에서 연다
 */
@Component
@RequiredArgsConstructor
public class ObjectionReader {

    private final ObjectionRepository objectionRepository;

    public Objection getObjection(UUID objectionId) {
        return objectionRepository.findById(objectionId)
                .orElseThrow(() -> new BusinessException(ObjectionErrorCode.OBJECTION_NOT_FOUND));
    }

    public Objection getObjectionByFeedbackId(UUID feedbackId) {
        return objectionRepository.findByFeedbackId(feedbackId)
                .orElseThrow(() -> new BusinessException(ObjectionErrorCode.OBJECTION_NOT_FOUND));
    }

    /** 탈퇴 정산용. 없거나 이미 처리됐으면 빈 값 (탈퇴를 막지 않도록 예외를 던지지 않는다) */
    public Optional<Objection> findPendingByFeedbackId(UUID feedbackId) {
        return objectionRepository.findByFeedbackId(feedbackId).filter(Objection::isPending);
    }

    /** status가 null이면 전체 */
    public Page<Objection> getObjections(ObjectionStatus status, Pageable pageable) {
        return status == null
                ? objectionRepository.findAll(pageable)
                : objectionRepository.findAllByStatus(status, pageable);
    }

}
