package com.feedbacker.global.outbox;

import com.feedbacker.global.outbox.OutboxService.OutboxEventRecorded;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;

/** 아웃박스 전달: 커밋 직후 1차 시도, 실패한 건은 스케줄러가 최대 횟수까지 재시도 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    static final int MAX_ATTEMPTS = 10;
    private static final int BATCH_SIZE = 100;
    // 방금 저장돼 즉시 전달 중인 행은 건너뛴다
    private static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    private final OutboxService outboxService;

    // 아웃박스에 생성 이후 실행 (트랜잭션 분리)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relayAfterCommit(OutboxEventRecorded recorded) {
        relay(recorded.id());
    }

    // 1분마다 전달되지 않은 행 재시도 (저장 순이라 같은 회원의 가입이 탈퇴보다 먼저 전달된다)
    @Scheduled(fixedDelay = 60_000)
    public void retryPending() {
        try {
            for (Long id : outboxService.findRetryableIds(Instant.now().minus(RETRY_AFTER), MAX_ATTEMPTS, BATCH_SIZE)) {
                relay(id);
            }
        } catch (Exception e) {
            log.error("아웃박스 재전달 조회 실패 (다음 주기에 재시도)", e);
        }
    }

    private void relay(Long id) {
        try {
            outboxService.relay(id);
        } catch (Exception e) {
            onFailure(id, e);
        }
    }

    // 실패시 재시도 횟수 저장
    private void onFailure(Long id, Exception cause) {
        try {
            int attempts = outboxService.recordFailure(id, cause).orElse(0);
            if (attempts >= MAX_ATTEMPTS) {
                log.error("아웃박스 전달 {}회 실패, 재시도를 중단합니다. outboxEventId={}", attempts, id, cause);
            } else {
                log.warn("아웃박스 전달 실패 ({}회, 스케줄러가 재시도). outboxEventId={}", attempts, id, cause);
            }
        } catch (Exception e) {
            log.error("아웃박스 전달 실패 기록에 실패했습니다. outboxEventId={}", id, cause);
        }
    }
}
