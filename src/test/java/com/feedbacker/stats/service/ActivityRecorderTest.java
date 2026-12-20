package com.feedbacker.stats.service;

import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.feedbacker.global.common.ClientPlatform.IOS;
import static com.feedbacker.global.common.ClientPlatform.WEB;
import static org.mockito.Mockito.*;

@DisplayName("회원 활동 기록")
class ActivityRecorderTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 20);
    private static final Instant LAST_SECOND_OF_DAY = Instant.parse("2026-12-20T14:59:59Z"); // KST 23:59:59

    private final MemberDailyActivityRepository repository = mock(MemberDailyActivityRepository.class);
    private final Clock clock = mock(Clock.class);
    private final UUID memberId = UUID.randomUUID();
    private final ActivityRecorder recorder = createRecorder();

    private ActivityRecorder createRecorder() {
        when(clock.withZone(any())).thenReturn(clock);
        when(clock.getZone()).thenReturn(java.time.ZoneId.of("Asia/Seoul"));
        when(clock.instant()).thenReturn(LAST_SECOND_OF_DAY);
        return new ActivityRecorder(repository, clock);
    }

    @Test
    @DisplayName("같은 날 여러 번 요청해도 플랫폼마다 한 번만 저장한다")
    void oncePerPlatform() {
        recorder.record(memberId, WEB);
        recorder.record(memberId, WEB);
        recorder.record(memberId, IOS);

        verify(repository, times(1)).insertIfAbsent(DAY, memberId, WEB);
        verify(repository, times(1)).insertIfAbsent(DAY, memberId, IOS);
        verifyNoMoreInteractions(repository);
    }

    @Test
    @DisplayName("한국 시간으로 자정이 지나면 새 날짜로 다시 저장한다")
    void seoulMidnight() {
        recorder.record(memberId, WEB);
        when(clock.instant()).thenReturn(LAST_SECOND_OF_DAY.plusSeconds(1));
        recorder.record(memberId, WEB);

        verify(repository).insertIfAbsent(DAY, memberId, WEB);
        verify(repository).insertIfAbsent(DAY.plusDays(1), memberId, WEB);
    }

    @Test
    @DisplayName("기본 시간대가 다른 시계를 받아도 한국 날짜로 저장한다")
    void convertsZone() {
        Clock utc = Clock.fixed(LAST_SECOND_OF_DAY.plusSeconds(1), ZoneOffset.UTC);
        new ActivityRecorder(repository, utc).record(memberId, WEB);
        verify(repository).insertIfAbsent(DAY.plusDays(1), memberId, WEB);
    }

    @Test
    @DisplayName("저장에 실패해도 예외를 던지지 않고, 다음 요청에서 다시 시도한다")
    void retriesAfterFailure() {
        doThrow(new DataAccessResourceFailureException("DB 오류")).doNothing()
                .when(repository).insertIfAbsent(DAY, memberId, WEB);

        recorder.record(memberId, WEB);
        recorder.record(memberId, WEB);
        recorder.record(memberId, WEB);

        verify(repository, times(2)).insertIfAbsent(DAY, memberId, WEB);
    }
}
