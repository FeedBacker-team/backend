package com.feedbacker.stats.domain.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.domain.dto.DailySignupStats;

import java.time.LocalDate;

/** 오늘 현재까지의 요약. dau·mau가 null이면 아직 집계할 수 없다는 뜻 */
public record StatsSummaryResponse(
        LocalDate date,

        @JsonProperty("total_members")
        long totalMembers,

        long signups,

        long withdrawals,

        Long dau,

        Long mau
) {
    public static StatsSummaryResponse of(DailySignupStats signup, DailyActivityStats activity) {
        return new StatsSummaryResponse(
                signup.date(),
                signup.totalMembers(),
                signup.signups(),
                signup.withdrawals(),
                activity.dau(),
                activity.mau()
        );
    }
}
