package com.feedbacker.member.humidity;

import java.math.BigDecimal;
import java.time.Duration;

public final class HumidityPolicy {

    private HumidityPolicy(){}

    // 최대 습도
    public static final BigDecimal MAX =
            new BigDecimal("100.00");

    // 피드백 채택 보상
    public static final BigDecimal FEEDBACK_REWARD =
            new BigDecimal("3.00");

    // QA 정상 완료 보상
    public static final BigDecimal QA_REWARD =
            new BigDecimal("0.50");

    // 노쇼 감점
    public static final BigDecimal NO_SHOW =
            new BigDecimal("2.00");

    // 미활동 감점
    public static final BigDecimal DECAY =
            new BigDecimal("0.50");

    // 미활동 감점 하한선
    public static final BigDecimal DECAY_FLOOR =
            new BigDecimal("30.00");

    // 미활동 판단 기간
    public static final Duration INACTIVE_PERIOD =
            Duration.ofDays(30);

    // 미활동 감점 주기
    public static final Duration DECAY_INTERVAL =
            Duration.ofDays(7);

}
