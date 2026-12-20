package com.feedbacker.stats.domain.dto;

import com.feedbacker.global.common.ClientPlatform;

import java.time.LocalDate;
import java.util.Map;

/**
 * 하루치 활동 집계 (KST 기준).
 *
 * @param dau           그날 활동한 회원 수 (여러 플랫폼을 써도 1명)
 * @param dauByPlatform 플랫폼별 활동 회원 수. 여러 플랫폼을 쓴 회원 때문에 합계가 dau보다 클 수 있다
 * @param mau           그날을 포함한 최근 30일 동안 활동한 회원 수
 */
public record DailyActivityStats(
        LocalDate date,
        long dau,
        Map<ClientPlatform, Long> dauByPlatform,
        long mau
) {
}
