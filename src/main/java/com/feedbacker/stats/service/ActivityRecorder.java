package com.feedbacker.stats.service;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 로그인한 회원의 하루 활동을 기록한다. 인증된 모든 요청에서 호출되므로,
 * 오늘 이미 기록한 회원은 메모리에서 걸러 DB 쓰기를 보통 하루 한 번으로 줄인다.
 * 서버 재시작이나 동시 요청으로 중복 저장을 시도해도 DB의 PK가 막아준다
 */
@Slf4j
@Component
public class ActivityRecorder {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final MemberDailyActivityRepository memberDailyActivityRepository;
    private final Clock clock;

    private volatile RecordedDay recordedDay = new RecordedDay(LocalDate.MIN, Set.of());

    @Autowired
    public ActivityRecorder(MemberDailyActivityRepository memberDailyActivityRepository) {
        this(memberDailyActivityRepository, Clock.system(SEOUL));
    }

    ActivityRecorder(MemberDailyActivityRepository memberDailyActivityRepository, Clock clock) {
        this.memberDailyActivityRepository = memberDailyActivityRepository;
        this.clock = clock.withZone(SEOUL);
    }

    public void record(UUID memberId, ClientPlatform platform) {
        LocalDate today = LocalDate.now(clock);
        Set<Activity> recorded = recordedOn(today);
        Activity activity = new Activity(memberId, platform);
        if (recorded.contains(activity)) {
            return;
        }
        try {
            memberDailyActivityRepository.insertIfAbsent(today, memberId, platform);
            recorded.add(activity);
        } catch (RuntimeException e) {
            log.warn("회원 활동 기록에 실패했습니다.", e);
        }
    }

    /** 날짜가 바뀌면 어제 기록을 버리고 새로 시작한다 */
    private Set<Activity> recordedOn(LocalDate today) {
        RecordedDay current = recordedDay;
        if (current.date().equals(today)) {
            return current.activities();
        }
        synchronized (this) {
            if (!recordedDay.date().equals(today)) {
                recordedDay = new RecordedDay(today, ConcurrentHashMap.newKeySet());
            }
            return recordedDay.activities();
        }
    }

    private record Activity(UUID memberId, ClientPlatform platform) {
    }

    private record RecordedDay(LocalDate date, Set<Activity> activities) {
    }
}
