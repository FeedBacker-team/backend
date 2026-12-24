package com.feedbacker.stats.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class RetentionRepository {

    private final JdbcClient jdbcClient;

    /**
     * from~to에 가입한 회원을 가입 주(월요일 시작)별로 묶어, 가입 후 정확히 N일째에 활동한 회원 수를 센다.
     * 탈퇴한 회원도 가입자에 포함하며, 가입자가 없는 주는 결과에 없다
     */
    public List<CohortCount> countByWeek(LocalDate from, LocalDate to) {
        return jdbcClient.sql("""
                        SELECT CAST(date_trunc('week', s.signup_date) AS date) AS week_start,
                               COUNT(*) AS signups,
                               COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM member_daily_activity a
                                   WHERE a.member_id = s.member_id AND a.activity_date = s.signup_date + 1)) AS d1,
                               COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM member_daily_activity a
                                   WHERE a.member_id = s.member_id AND a.activity_date = s.signup_date + 7)) AS d7,
                               COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM member_daily_activity a
                                   WHERE a.member_id = s.member_id AND a.activity_date = s.signup_date + 14)) AS d14,
                               COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM member_daily_activity a
                                   WHERE a.member_id = s.member_id AND a.activity_date = s.signup_date + 30)) AS d30
                        FROM member_signup_log s
                        WHERE s.signup_date BETWEEN :from AND :to
                        GROUP BY week_start
                        """)
                .param("from", from)
                .param("to", to)
                .query((rs, rowNum) -> new CohortCount(
                        rs.getObject("week_start", LocalDate.class), rs.getLong("signups"),
                        rs.getLong("d1"), rs.getLong("d7"), rs.getLong("d14"), rs.getLong("d30")))
                .list();
    }

    public record CohortCount(LocalDate weekStart, long signups, long d1, long d7, long d14, long d30) {
    }
}
