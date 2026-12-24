package com.feedbacker.stats.service;

import com.feedbacker.stats.domain.dto.response.RetentionResponse;
import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import com.feedbacker.stats.repository.RetentionRepository;
import com.feedbacker.stats.repository.RetentionRepository.CohortCount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RetentionStatsService {

    private final RetentionRepository retentionRepository;
    private final MemberDailyActivityRepository memberDailyActivityRepository;

    /** today 기준으로 이미 끝난 최근 weeks개 주의 리텐션. 가입자가 없는 주도 포함한다 */
    @Transactional(readOnly = true)
    public RetentionResponse getWeekly(LocalDate today, int weeks) {
        LocalDate thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); // today가 속한 주의 월요일 찾기
        LocalDate from = thisMonday.minusWeeks(weeks);

        Map<LocalDate, CohortCount> counts = retentionRepository.countByWeek(from, thisMonday.minusDays(1)).stream()
                .collect(Collectors.toMap(CohortCount::weekStart, Function.identity()));
        // 기록이 하나도 없으면 모든 값을 집계할 수 없다고 본다
        LocalDate firstDate = memberDailyActivityRepository.findFirstDate().orElse(LocalDate.MAX);

        List<RetentionResponse.Cohort> cohorts = new ArrayList<>();
        for (LocalDate start = from; start.isBefore(thisMonday); start = start.plusWeeks(1)) {
            CohortCount count = counts.getOrDefault(start, new CohortCount(start, 0, 0, 0, 0, 0));
            cohorts.add(new RetentionResponse.Cohort(
                    start, start.plusDays(6), count.signups(),
                    rate(count, count.d1(), 1, firstDate, today),
                    rate(count, count.d7(), 7, firstDate, today),
                    rate(count, count.d14(), 14, firstDate, today),
                    rate(count, count.d30(), 30, firstDate, today)));
        }
        return new RetentionResponse(cohorts);
    }

    /** 그 주 가입자 전원의 N일째가 활동 기록 기간 안에 있고 이미 끝났을 때만 계산한다 */
    private static Double rate(CohortCount count, long returned, int day, LocalDate firstDate, LocalDate today) {
        LocalDate firstTarget = count.weekStart().plusDays(day);
        LocalDate lastTarget = firstTarget.plusDays(6);
        if (count.signups() == 0 || firstTarget.isBefore(firstDate) || !lastTarget.isBefore(today)) {
            return null;
        }
        return Math.round(returned * 1000.0 / count.signups()) / 10.0;
    }
}
