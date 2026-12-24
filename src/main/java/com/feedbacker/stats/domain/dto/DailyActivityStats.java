package com.feedbacker.stats.domain.dto;

import com.feedbacker.global.common.ClientPlatform;

import java.time.LocalDate;
import java.util.Map;

/**
 * 하루치 활동 집계 (KST 기준). 활동 기록이 부족해 집계할 수 없는 값은 0이 아니라 null이다.
 *
 * @param dau           그날 활동한 회원 수 (여러 플랫폼을 써도 1명). 기록을 시작하기 전이면 null
 * @param dauByPlatform 플랫폼별 활동 회원 수. 여러 플랫폼을 쓴 회원 때문에 합계가 dau보다 클 수 있다.
 *                      기록을 시작하기 전이면 null
 * @param mau           그날을 포함한 최근 30일 동안 활동한 회원 수. 기록이 30일 치 쌓이기 전이면 null
 */
public record DailyActivityStats(
        LocalDate date,
        Long dau,
        Map<ClientPlatform, Long> dauByPlatform,
        Long mau
) {
}
