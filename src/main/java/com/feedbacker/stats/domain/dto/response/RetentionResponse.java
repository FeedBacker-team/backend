package com.feedbacker.stats.domain.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.List;

/** 가입 주차별 리텐션. 오래된 주부터 정렬된다 */
public record RetentionResponse(List<Cohort> cohorts) {

    /**
     * 같은 주(월~일)에 가입한 회원의 재방문율(%, 소수점 첫째 자리).
     * dN은 가입 후 정확히 N일째에 활동한 비율이며, null이면 아직 집계할 수 없다는 뜻 (0%와 다름)
     */
    public record Cohort(
            @JsonProperty("start_date")
            LocalDate startDate,

            @JsonProperty("end_date")
            LocalDate endDate,

            long signups,

            Double d1,

            Double d7,

            Double d14,

            Double d30
    ) {
    }
}
