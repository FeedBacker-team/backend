package com.feedbacker.stats;

import com.feedbacker.stats.domain.dto.response.RetentionResponse.Cohort;
import com.feedbacker.stats.repository.MemberDailyActivityRepository;
import com.feedbacker.stats.repository.RetentionRepository;
import com.feedbacker.stats.service.RetentionStatsService;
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
import java.util.UUID;

import static com.feedbacker.global.common.ClientPlatform.IOS;
import static com.feedbacker.global.common.ClientPlatform.WEB;
import static org.assertj.core.api.Assertions.assertThat;

/** PostgreSQL 전용 SQL을 쓰므로 STATS_TEST_DB_URL을 지정했을 때만 실행한다 */
@EnabledIfEnvironmentVariable(named = "STATS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
@DataJpaTest(properties = {
        "spring.datasource.url=${STATS_TEST_DB_URL}",
        "spring.datasource.username=${STATS_TEST_DB_USER}",
        "spring.datasource.password=${STATS_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MemberDailyActivityRepository.class, RetentionRepository.class, RetentionStatsService.class})
@DisplayName("가입 주차별 리텐션")
class RetentionStatsPostgresTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalDate SUNDAY = MONDAY.plusDays(6);

    @Autowired MemberDailyActivityRepository activities;
    @Autowired RetentionStatsService service;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void createTempTables() {
        // 임시 테이블은 테스트 트랜잭션 종료 시 제거되며 기존 데이터를 사용하지 않는다
        jdbc.execute("""
                CREATE TEMP TABLE member_signup_log (
                    member_id uuid PRIMARY KEY, signup_date date NOT NULL, withdrawn_date date
                ) ON COMMIT DROP
                """);
        jdbc.execute("""
                CREATE TEMP TABLE member_daily_activity (
                    activity_date date NOT NULL, member_id uuid NOT NULL, platform varchar(10) NOT NULL,
                    PRIMARY KEY (activity_date, member_id, platform)
                ) ON COMMIT DROP
                """);
    }

    @Test
    @DisplayName("정확히 N일째 활동만 세고, 여러 플랫폼은 한 명으로, 탈퇴자는 가입자에 포함한다")
    void rates() {
        recordingStartedOn(MONDAY);
        signUp(MONDAY, 1, 7, 14, 30);
        signUp(SUNDAY, 1, 6, 8, 13, 15, 29, 31);
        UUID withdrawn = signUp(MONDAY.plusDays(2));
        jdbc.update("UPDATE member_signup_log SET withdrawn_date = ? WHERE member_id = ?", SUNDAY, withdrawn);
        signUp(MONDAY.minusDays(1), 1); // 이전 주 가입자
        signUp(SUNDAY.plusDays(1), 1);  // 다음 주 가입자

        assertThat(cohort(SUNDAY.plusDays(31)))
                .isEqualTo(new Cohort(MONDAY, SUNDAY, 3, 66.7, 33.3, 33.3, 33.3));
    }

    @Test
    @DisplayName("마지막 가입자의 N일째가 끝나야 값이 나온다")
    void notFinished() {
        recordingStartedOn(MONDAY);
        signUp(MONDAY, 1);

        assertThat(cohort(SUNDAY.plusDays(1)).d1()).isNull();
        assertThat(cohort(SUNDAY.plusDays(2)).d1()).isEqualTo(100.0);
        assertThat(cohort(SUNDAY.plusDays(7)).d7()).isNull();
        assertThat(cohort(SUNDAY.plusDays(8)).d7()).isEqualTo(0.0);
        assertThat(cohort(SUNDAY.plusDays(14)).d14()).isNull();
        assertThat(cohort(SUNDAY.plusDays(15)).d14()).isEqualTo(0.0);
        assertThat(cohort(SUNDAY.plusDays(30)).d30()).isNull();
        assertThat(cohort(SUNDAY.plusDays(31)).d30()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("활동 기록을 시작하기 전이 N일째에 걸치면 null이다")
    void beforeRecording() {
        recordingStartedOn(MONDAY.plusDays(7));
        signUp(MONDAY);

        assertThat(cohort(SUNDAY.plusDays(31))).isEqualTo(new Cohort(MONDAY, SUNDAY, 1, null, 0.0, 0.0, 0.0));
    }

    @Test
    @DisplayName("진행 중인 주는 빼고 끝난 주만 오래된 순으로 주며, 가입자가 없는 주도 포함한다")
    void weeks() {
        assertThat(service.getWeekly(SUNDAY, 2).cohorts()).containsExactly(
                new Cohort(MONDAY.minusWeeks(2), SUNDAY.minusWeeks(2), 0, null, null, null, null),
                new Cohort(MONDAY.minusWeeks(1), SUNDAY.minusWeeks(1), 0, null, null, null, null));
        assertThat(service.getWeekly(SUNDAY.plusDays(1), 1).cohorts()).extracting(Cohort::startDate)
                .containsExactly(MONDAY);
    }

    private Cohort cohort(LocalDate today) {
        return service.getWeekly(today, 10).cohorts().stream()
                .filter(cohort -> cohort.startDate().equals(MONDAY)).findFirst().orElseThrow();
    }

    private void recordingStartedOn(LocalDate date) {
        activities.insertIfAbsent(date, UUID.randomUUID(), WEB);
    }

    private UUID signUp(LocalDate date, int... activeDays) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO member_signup_log (member_id, signup_date) VALUES (?, ?)", id, date);
        for (int day : activeDays) {
            activities.insertIfAbsent(date.plusDays(day), id, WEB);
            activities.insertIfAbsent(date.plusDays(day), id, IOS);
        }
        return id;
    }
}
