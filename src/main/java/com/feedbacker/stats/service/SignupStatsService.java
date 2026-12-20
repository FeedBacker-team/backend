package com.feedbacker.stats.service;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.AuthProvider;
import com.feedbacker.stats.domain.dto.DailySignupStats;
import com.feedbacker.stats.repository.MemberSignupLogRepository;
import com.feedbacker.stats.repository.MemberSignupLogRepository.SignupCount;
import com.feedbacker.stats.repository.MemberSignupLogRepository.WithdrawalCount;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SignupStatsService {

    private final MemberSignupLogRepository memberSignupLogRepository;

    /** from~to의 일별 가입·탈퇴 집계. 가입자가 없는 날도 0으로 포함 */
    @Transactional(readOnly = true)
    public List<DailySignupStats> getDaily(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "조회 시작일은 종료일보다 늦을 수 없습니다.");
        }

        Map<LocalDate, List<SignupCount>> signups = memberSignupLogRepository.countSignups(from, to).stream()
                .collect(Collectors.groupingBy(SignupCount::getDate));
        Map<LocalDate, Long> withdrawals = memberSignupLogRepository.countWithdrawals(from, to).stream()
                .collect(Collectors.toMap(WithdrawalCount::getDate, WithdrawalCount::getCount));
        long totalMembers = memberSignupLogRepository.countMembersBefore(from);

        List<DailySignupStats> result = new ArrayList<>();
        // from 날 부터 to 날 까지 하루씩 진행
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            Map<ClientPlatform, Long> byPlatform = zeroFilled(ClientPlatform.class);
            Map<AuthProvider, Long> byProvider = zeroFilled(AuthProvider.class);
            long signupCount = 0;
            // 각 날짜에 가입정보 row 하나씩 진행
            for (SignupCount row : signups.getOrDefault(date, List.of())) {
                byPlatform.merge(row.getPlatform(), row.getCount(), Long::sum);
                byProvider.merge(row.getProvider(), row.getCount(), Long::sum);
                signupCount += row.getCount();
            }
            long withdrawalCount = withdrawals.getOrDefault(date, 0L);
            totalMembers += signupCount - withdrawalCount;
            result.add(new DailySignupStats(
                    date, signupCount, byPlatform, byProvider, withdrawalCount, totalMembers));
        }
        return result;
    }

    // 모든 항목이 0인 Map을 생성
    // ClientPlatform -> {WEB=0, IOS=0, ANDROID=0}
    // AuthProvider -> {EMAIL=0, KAKAO=0}
    private static <E extends Enum<E>> Map<E, Long> zeroFilled(Class<E> type) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        return counts;
    }
}
