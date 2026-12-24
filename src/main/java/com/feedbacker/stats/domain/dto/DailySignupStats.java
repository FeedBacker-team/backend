package com.feedbacker.stats.domain.dto;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.AuthProvider;

import java.time.LocalDate;
import java.util.Map;

/**
 * 하루치 가입·탈퇴 집계 (KST 기준).
 *
 * @param totalMembers 그날이 끝난 시점의 전체 회원 수
 */
public record DailySignupStats(
        LocalDate date,
        long signups,
        Map<ClientPlatform, Long> signupsByPlatform,
        Map<AuthProvider, Long> signupsByProvider,
        long withdrawals,
        long totalMembers
) {
}
