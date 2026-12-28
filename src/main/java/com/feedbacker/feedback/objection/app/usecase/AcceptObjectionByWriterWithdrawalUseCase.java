package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * 모집글 작성자 탈퇴로 feedback 모듈이 자동 인용한 이의제기의 기록을 맞춘다.
 * 피드백 상태 변경·보상 지급은 이미 끝나 있다. FeedbackPostDeleteService.deleteAllByWriter가 회원 탈퇴 트랜잭션 안에서 호출한다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AcceptObjectionByWriterWithdrawalUseCase {

    private final ObjectionReader objectionReader;

    public void execute(UUID feedbackId) {
        // 회원 탈퇴를 막지 않도록, 기록이 없거나 이미 처리됐으면 경고만 남기고 넘어간다
        Optional<Objection> objection = objectionReader.findPendingByFeedbackId(feedbackId);
        if (objection.isEmpty()) {
            log.warn("정산할 대기 중 이의제기가 없습니다. feedbackId={}", feedbackId);
            return;
        }
        objection.get().acceptByWriterWithdrawal();
    }
}
