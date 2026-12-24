package com.feedbacker.stats;

import com.feedbacker.global.common.CustomException;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import com.feedbacker.stats.service.ActivityStatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static com.feedbacker.global.common.ClientPlatform.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** generate_series 등 PostgreSQL 전용 SQL을 쓰므로 STATS_TEST_DB_URL을 지정했을 때만 실행한다 */
@EnabledIfEnvironmentVariable(named = "STATS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
@DataJpaTest(properties = {
        "spring.datasource.url=${STATS_TEST_DB_URL}",
        "spring.datasource.username=${STATS_TEST_DB_USER}",
        "spring.datasource.password=${STATS_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MemberDailyActivityRepository.class, ActivityStatsService.class})
@DisplayName("일별 DAU·MAU 집계")
class ActivityStatsPostgresTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 19);
    private static final LocalDate DAY2 = DAY1.plusDays(1);

    @Autowired MemberDailyActivityRepository activities;
    @Autowired ActivityStatsService service;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void createTempTable() {
        // 임시 테이블은 테스트 트랜잭션 종료 시 제거되며 기존 데이터를 사용하지 않는다
        jdbc.execute("""
                CREATE TEMP TABLE member_daily_activity (
                    activity_date date NOT NULL, member_id uuid NOT NULL, platform varchar(10) NOT NULL,
                    PRIMARY KEY (activity_date, member_id, platform)
                ) ON COMMIT DROP
                """);
    }

    @Test
    @DisplayName("중복 없이 세고, 활동이 없는 날도 0으로 포함한다")
    void daily() {
        UUID both = UUID.randomUUID();
        activities.insertIfAbsent(DAY1, both, WEB);
        activities.insertIfAbsent(DAY1, both, WEB); // 중복 저장
        activities.insertIfAbsent(DAY1, both, IOS);
        activities.insertIfAbsent(DAY1, UUID.randomUUID(), WEB);

        assertThat(service.getDaily(DAY1, DAY2)).containsExactly(
                new DailyActivityStats(DAY1, 2L, Map.of(WEB, 2L, IOS, 1L, ANDROID, 0L), null),
                new DailyActivityStats(DAY2, 0L, Map.of(WEB, 0L, IOS, 0L, ANDROID, 0L), null));
    }

    @Test
    @DisplayName("기록을 시작하기 전의 DAU와 30일 치가 쌓이기 전의 MAU는 null이다")
    void unavailable() {
        LocalDate firstDate = DAY1.minusDays(28);
        activities.insertIfAbsent(firstDate, UUID.randomUUID(), WEB);

        assertThat(service.getDaily(firstDate.minusDays(1), firstDate)).containsExactly(
                new DailyActivityStats(firstDate.minusDays(1), null, null, null),
                new DailyActivityStats(firstDate, 1L, Map.of(WEB, 1L, IOS, 0L, ANDROID, 0L), null));
        assertThat(service.getDaily(DAY1, DAY2)).extracting(DailyActivityStats::mau).containsExactly(null, 1L);
    }

    @Test
    @DisplayName("기록이 하나도 없으면 모두 null이다")
    void noRecords() {
        assertThat(service.getDaily(DAY1, DAY1)).containsExactly(new DailyActivityStats(DAY1, null, null, null));
    }

    @Test
    @DisplayName("MAU는 29일 전 활동까지 포함하고 30일 전 활동은 제외한다")
    void mauWindow() {
        activities.insertIfAbsent(DAY1.minusDays(29), UUID.randomUUID(), WEB);

        assertThat(service.getDaily(DAY1, DAY2)).extracting(DailyActivityStats::mau).containsExactly(1L, 0L);
    }

    @Test
    @DisplayName("시작일이 종료일보다 늦으면 거절한다")
    void invalidRange() {
        assertThatThrownBy(() -> service.getDaily(DAY2, DAY1)).isInstanceOf(CustomException.class);
    }
}
