package com.feedbacker.global.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 트랜잭셔널 아웃박스.
 * 발행하는 트랜잭션 안에서 이벤트를 저장해 두고, 커밋 후 별도 트랜잭션에서 스프링 이벤트로 발행한다.
 * 리스너는 그 트랜잭션 안에서 동기로 실행되며, 예외를 던지면 롤백돼 행이 남고 OutboxRelay가 재전달한다.
 * 같은 이벤트가 다시 올 수 있으므로 리스너는 멱등해야 하고, 처리 시각 대신 이벤트에 담긴 시각을 써야 한다
 */
@Service
@RequiredArgsConstructor
public class OutboxService {

    // 저장 형식이 웹 설정에 따라 바뀌지 않도록 아웃박스 전용으로 둔다
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int ERROR_MAX_LENGTH = 1000;

    private final OutboxEventRepository outboxEventRepository;
    private final ApplicationEventPublisher eventPublisher;

    /** 발행하는 트랜잭션 안에서만 호출할 수 있다. 커밋되면 OutboxRelay가 바로 전달을 시도한다 */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Object event) {
        OutboxEvent saved = outboxEventRepository.save(OutboxEvent.of(
                event.getClass().getName(), JSON.writeValueAsString(event), Instant.now()));
        eventPublisher.publishEvent(new OutboxEventRecorded(saved.getId()));
    }

    /** 저장된 아웃박스를 찾고 해당되는 이벤트 발행 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void relay(Long id) {
        outboxEventRepository.findByIdForUpdate(id).ifPresent(outbox -> {
            eventPublisher.publishEvent(deserialize(outbox));
            outboxEventRepository.delete(outbox);
        });
    }

    /** 실패 기록 후 증가된 시도 횟수 반환 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<Integer> recordFailure(Long id, Exception e) {
        outboxEventRepository.recordFailure(id, truncate(String.valueOf(e)));
        return outboxEventRepository.findById(id).map(OutboxEvent::getAttempts);
    }

    @Transactional(readOnly = true)
    public List<Long> findRetryableIds(Instant before, int maxAttempts, int limit) {
        return outboxEventRepository.findRetryableIds(before, maxAttempts, PageRequest.of(0, limit));
    }

    // 아웃박스에 저장한 이벤트 이름 찾기
    private static Object deserialize(OutboxEvent outbox) {
        try {
            return JSON.readValue(outbox.getPayload(), Class.forName(outbox.getEventType()));
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("이벤트 클래스를 찾을 수 없습니다: " + outbox.getEventType(), e);
        }
    }

    private static String truncate(String message) {
        return message.length() <= ERROR_MAX_LENGTH ? message : message.substring(0, ERROR_MAX_LENGTH);
    }

    /** 아웃박스 저장 알림 (커밋 후 즉시 전달용) */
    record OutboxEventRecorded(Long id) { }
}
