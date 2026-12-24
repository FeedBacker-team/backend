package com.feedbacker.stats.listener;

import com.feedbacker.member.MemberSignedUpEvent;
import com.feedbacker.member.MemberWithdrawnEvent;
import com.feedbacker.stats.domain.MemberSignupLog;
import com.feedbacker.stats.repository.MemberSignupLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/** 가입·탈퇴를 통계용으로 기록. 가입·탈퇴와 같은 트랜잭션에서 실행된다 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberSignupLogListener {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final MemberSignupLogRepository memberSignupLogRepository;

    // 가입 처리
    @EventListener
    public void handle(MemberSignedUpEvent event) {
        memberSignupLogRepository.save(MemberSignupLog.of(
                event.memberId(), LocalDate.now(SEOUL), event.provider(), event.platform()));
    }

    // 탈퇴 처리
    @Order(3)
    @EventListener
    public void handle(MemberWithdrawnEvent event) {
        int updated = memberSignupLogRepository.markWithdrawn(event.memberId(), LocalDate.now(SEOUL));
        if (updated == 0) {
            log.warn("가입 기록이 없어 탈퇴 통계에서 누락됩니다. memberId={}", event.memberId());
        }
    }
}
