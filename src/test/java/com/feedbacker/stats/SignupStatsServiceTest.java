package com.feedbacker.stats;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.AuthProvider;
import com.feedbacker.stats.domain.MemberSignupLog;
import com.feedbacker.stats.domain.dto.DailySignupStats;
import com.feedbacker.stats.repository.MemberSignupLogRepository;
import com.feedbacker.stats.service.SignupStatsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.feedbacker.global.common.ClientPlatform.*;
import static com.feedbacker.member.AuthProvider.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:signup-stats;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SignupStatsService.class)
@DisplayName("일별 가입·탈퇴 집계")
class SignupStatsServiceTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 18);
    private static final LocalDate DAY2 = DAY1.plusDays(1);
    private static final LocalDate DAY3 = DAY1.plusDays(2);

    @Autowired SignupStatsService service;
    @Autowired MemberSignupLogRepository logs;

    @Test
    @DisplayName("플랫폼·가입 방식별로 나누고, 빈 날은 0으로 채우며, 기간 밖 기록은 전체 회원 수에만 반영한다")
    void daily() {
        save(DAY1.minusDays(10), EMAIL, WEB, null);
        save(DAY1.minusDays(10), EMAIL, WEB, DAY1.minusDays(1)); // 조회 전에 탈퇴
        save(DAY1.minusDays(10), EMAIL, WEB, DAY3);              // 조회 기간에 탈퇴
        save(DAY1, EMAIL, WEB, null);
        save(DAY1, KAKAO, WEB, null);
        save(DAY1, KAKAO, IOS, DAY1);                            // 가입한 날 탈퇴
        save(DAY3, EMAIL, ANDROID, DAY3.plusDays(1));            // 조회 후에 탈퇴
        save(DAY3.plusDays(1), EMAIL, WEB, null);                // 조회 후에 가입

        List<DailySignupStats> result = service.getDaily(DAY1, DAY3);

        assertThat(result).containsExactly(
                new DailySignupStats(DAY1, 3, Map.of(WEB, 2L, IOS, 1L, ANDROID, 0L), Map.of(EMAIL, 1L, KAKAO, 2L, GOOGLE, 0L, NAVER, 0L), 1, 4),
                new DailySignupStats(DAY2, 0, Map.of(WEB, 0L, IOS, 0L, ANDROID, 0L), Map.of(EMAIL, 0L, KAKAO, 0L, GOOGLE, 0L, NAVER, 0L), 0, 4),
                new DailySignupStats(DAY3, 1, Map.of(WEB, 0L, IOS, 0L, ANDROID, 1L), Map.of(EMAIL, 1L, KAKAO, 0L, GOOGLE, 0L, NAVER, 0L), 1, 4));
    }

    @Test
    @DisplayName("시작일이 종료일보다 늦으면 거절한다")
    void invalidRange() {
        assertThatThrownBy(() -> service.getDaily(DAY2, DAY1)).isInstanceOf(CustomException.class);
    }

    private void save(LocalDate signup, AuthProvider provider, ClientPlatform platform, LocalDate withdrawn) {
        UUID id = UUID.randomUUID();
        logs.save(MemberSignupLog.of(id, signup, provider, platform));
        if (withdrawn != null) {
            logs.markWithdrawn(id, withdrawn);
        }
    }
}
