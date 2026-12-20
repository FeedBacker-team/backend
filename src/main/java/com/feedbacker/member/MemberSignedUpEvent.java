package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;

import java.util.UUID;

/**
 * 회원이 새로 가입했을 때 발행되는 이벤트 (이메일·카카오 공용).
 * 가입과 같은 트랜잭션 안에서 실행되므로, 리스너에서 예외가 나면 가입 전체가 취소된다.
 */
public record MemberSignedUpEvent(UUID memberId, AuthProvider provider, ClientPlatform platform) {
}
