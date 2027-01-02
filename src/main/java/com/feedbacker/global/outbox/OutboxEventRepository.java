package com.feedbacker.global.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** 전달할 행을 잠근다. 즉시 전달과 스케줄러(또는 여러 서버)가 같은 행을 동시에 전달하지 않게 한다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OutboxEvent o WHERE o.id = :id")
    Optional<OutboxEvent> findByIdForUpdate(@Param("id") Long id);

    /** 재전달 대상: 기준 시각 이전에 저장됐고 최대 횟수를 넘기지 않은 행 (저장 순) */
    @Query("SELECT o.id FROM OutboxEvent o WHERE o.createdAt < :before AND o.attempts < :maxAttempts ORDER BY o.id")
    List<Long> findRetryableIds(@Param("before") Instant before, @Param("maxAttempts") int maxAttempts, Pageable pageable);

    /** 실패 기록. 증가된 시도 횟수를 다시 조회하지 않도록 바로 UPDATE */
    @Modifying
    @Query("UPDATE OutboxEvent o SET o.attempts = o.attempts + 1, o.lastError = :error WHERE o.id = :id")
    int recordFailure(@Param("id") Long id, @Param("error") String error);
}
