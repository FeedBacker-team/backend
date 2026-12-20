package com.feedbacker.stats.domain.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.AuthProvider;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.domain.dto.DailySignupStats;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DailyUserStatsResponse(List<Day> days) {

    /** 하루치 통계. dau·dau_by_platform·mau가 null이면 집계할 수 없는 날이라는 뜻 (0명과 다름) */
    public record Day(
            LocalDate date,

            long signups,

            @JsonProperty("signups_by_platform")
            Map<ClientPlatform, Long> signupsByPlatform,

            @JsonProperty("signups_by_provider")
            Map<AuthProvider, Long> signupsByProvider,

            long withdrawals,

            @JsonProperty("total_members")
            long totalMembers,

            Long dau,

            @JsonProperty("dau_by_platform")
            Map<ClientPlatform, Long> dauByPlatform,

            Long mau
    ) {
        public static Day of(DailySignupStats signup, DailyActivityStats activity) {
            return new Day(
                    signup.date(),
                    signup.signups(),
                    signup.signupsByPlatform(),
                    signup.signupsByProvider(),
                    signup.withdrawals(),
                    signup.totalMembers(),
                    activity.dau(),
                    activity.dauByPlatform(),
                    activity.mau()
            );
        }
    }
}
