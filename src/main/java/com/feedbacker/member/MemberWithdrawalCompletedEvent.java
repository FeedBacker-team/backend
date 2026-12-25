package com.feedbacker.member;

import java.time.Instant;
import java.util.UUID;

/**
 * 탈퇴가 커밋된 뒤 아웃박스를 통해 발행되는 이벤트 (통계 등 탈퇴와 별도로 처리해도 되는 작업용).
 * 탈퇴와 함께 정리해야 하는 데이터는 MemberWithdrawnEvent를 쓴다.
 * 같은 이벤트가 다시 올 수 있으므로 리스너는 멱등해야 하고, 처리 시각이 아니라 withdrawnAt을 기준으로 삼아야 한다
 */
public record MemberWithdrawalCompletedEvent(UUID memberId, Instant withdrawnAt) {
}
