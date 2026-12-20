package com.feedbacker.stats.service;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import com.feedbacker.stats.repository.MemberDailyActivityRepository.PlatformCount;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActivityStatsService {

    private final MemberDailyActivityRepository memberDailyActivityRepository;

    /** from~to의 DAU·MAU */
    @Transactional(readOnly = true)
    public List<DailyActivityStats> getDaily(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "조회 시작일은 종료일보다 늦을 수 없습니다.");
        }

        Map<LocalDate, List<PlatformCount>> platformCounts =
                memberDailyActivityRepository.countActiveByPlatform(from, to).stream()
                        .collect(Collectors.groupingBy(PlatformCount::date));

        return memberDailyActivityRepository.countActive(from, to).stream()
                .map(count -> new DailyActivityStats(
                        count.date(),
                        count.dau(),
                        byPlatform(platformCounts.getOrDefault(count.date(), List.of())),
                        count.mau()))
                .toList();
    }

    // 플랫폼별 카운트 반환
    private static Map<ClientPlatform, Long> byPlatform(List<PlatformCount> counts) {
        Map<ClientPlatform, Long> result = new EnumMap<>(ClientPlatform.class);
        for (ClientPlatform platform : ClientPlatform.values()) {
            result.put(platform, 0L);
        }
        counts.forEach(count -> result.put(count.platform(), count.count()));
        return result;
    }
}
