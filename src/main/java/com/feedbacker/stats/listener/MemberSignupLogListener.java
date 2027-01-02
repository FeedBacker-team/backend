package com.feedbacker.stats.listener;

import com.feedbacker.member.MemberSignedUpEvent;
import com.feedbacker.member.MemberWithdrawalCompletedEvent;
import com.feedbacker.stats.domain.MemberSignupLog;
import com.feedbacker.stats.repository.MemberSignupLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 가입·탈퇴를 통계용으로 기록.
 * 가입·탈퇴가 커밋된 뒤 아웃박스 전달 트랜잭션에서 기록해, 통계 저장이 실패해도 가입·탈퇴는 유지된다.
 * 예외를 삼키면 전달 성공으로 보고 아웃박스가 지워지므로 그대로 던진다. 실패한 이벤트는 재전달된다.
 */
@Component
@RequiredArgsConstructor
public class MemberSignupLogListener {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final MemberSignupLogRepository memberSignupLogRepository;

    // 가입 처리: 재전달돼도 member_id가 PK라 같은 값으로 덮어쓸 뿐이다
    @EventListener
    public void handle(MemberSignedUpEvent event) {
        memberSignupLogRepository.save(MemberSignupLog.of(
                event.memberId(), toSeoulDate(event.signedUpAt()), event.provider(), event.platform()));
    }

    // 탈퇴 처리: 재전달돼도 같은 날짜로 덮어쓸 뿐이다
    // 가입 이벤트가 아직 전달되지 않았으면 기록이 없으므로 예외를 던져 재시도한다 (재전달은 저장 순이라 가입이 먼저 처리된다)
    @EventListener
    public void handle(MemberWithdrawalCompletedEvent event) {
        int updated = memberSignupLogRepository.markWithdrawn(event.memberId(), toSeoulDate(event.withdrawnAt()));
        if (updated == 0) {
            throw new IllegalStateException("가입 기록이 없어 탈퇴일을 기록하지 못했습니다. memberId=" + event.memberId());
        }
    }

    private static LocalDate toSeoulDate(Instant instant) {
        return LocalDate.ofInstant(instant, SEOUL);
    }
}
