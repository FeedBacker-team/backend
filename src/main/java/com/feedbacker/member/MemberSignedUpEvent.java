package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;

import java.time.Instant;
import java.util.UUID;

/**
 * 회원이 새로 가입했을 때 발행되는 이벤트 (이메일·카카오 공용).
 * 가입 트랜잭션에서는 아웃박스(outbox_event)에만 저장되고, 이 이벤트는 커밋 후 별도 트랜잭션에서 발행된다.
 * 리스너는 그 트랜잭션 안에서 동기로 실행되며, 예외를 던지면 이벤트가 남아 재발행된다. 가입은 유지된다.
 * 같은 이벤트가 다시 올 수 있으므로 리스너는 멱등해야 하고,
 * 재발행은 한참 뒤에 일어날 수 있으므로 처리 시각이 아니라 signedUpAt을 기준으로 삼아야 한다.
 */
public record MemberSignedUpEvent(UUID memberId, AuthProvider provider, ClientPlatform platform, Instant signedUpAt) {
}
