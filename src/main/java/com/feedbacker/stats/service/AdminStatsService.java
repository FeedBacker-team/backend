package com.feedbacker.stats.service;

import com.feedbacker.global.common.CustomException;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.domain.dto.DailySignupStats;
import com.feedbacker.stats.domain.dto.response.DailyUserStatsResponse;
import com.feedbacker.stats.domain.dto.response.RetentionResponse;
import com.feedbacker.stats.domain.dto.response.StatsSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 관리자 통계 조회. 가입 집계와 활동 집계를 합쳐서 응답한다 */
@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int DEFAULT_DAYS = 30;
    private static final int MAX_RETENTION_WEEKS = 26;

    private final SignupStatsService signupStatsService;
    private final ActivityStatsService activityStatsService;
    private final RetentionStatsService retentionStatsService;

    @Transactional(readOnly = true)
    public StatsSummaryResponse getSummary() {
        LocalDate today = LocalDate.now(SEOUL);
        return StatsSummaryResponse.of(
                signupStatsService.getDaily(today, today).getFirst(),
                activityStatsService.getDaily(today, today).getFirst());
    }

    /** to를 생략하면 오늘, from을 생략하면 to까지 30일을 조회한다 */
    @Transactional(readOnly = true)
    public DailyUserStatsResponse getDaily(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(SEOUL);
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(DEFAULT_DAYS - 1) : from;
        validatePeriod(start, end, today);

        Map<LocalDate, DailyActivityStats> activities = activityStatsService.getDaily(start, end).stream()
                .collect(Collectors.toMap(DailyActivityStats::date, Function.identity()));
        List<DailySignupStats> signups = signupStatsService.getDaily(start, end);
        return new DailyUserStatsResponse(signups.stream()
                .map(signup -> DailyUserStatsResponse.Day.of(signup, activities.get(signup.date())))
                .toList());
    }

    @Transactional(readOnly = true)
    public RetentionResponse getRetention(int weeks) {
        if (weeks < 1 || weeks > MAX_RETENTION_WEEKS) {
            throw new CustomException(HttpStatus.BAD_REQUEST,
                    "조회할 주 수는 1~" + MAX_RETENTION_WEEKS + " 사이여야 합니다.");
        }
        return retentionStatsService.getWeekly(LocalDate.now(SEOUL), weeks);
    }

    private static void validatePeriod(LocalDate from, LocalDate to, LocalDate today) {
        if (from.isAfter(to)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "조회 시작일은 종료일보다 늦을 수 없습니다.");
        }
        if (to.isAfter(today)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "오늘 이후 날짜는 조회할 수 없습니다.");
        }
        if (from.isBefore(to.minusYears(1))) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "조회 기간은 최대 1년입니다.");
        }
    }
}
