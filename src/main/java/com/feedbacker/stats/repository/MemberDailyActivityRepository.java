package com.feedbacker.stats.repository;

import com.feedbacker.global.common.ClientPlatform;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class MemberDailyActivityRepository {

    private final JdbcClient jdbcClient;

    /** 활동 기록 추가. 같은 날 같은 플랫폼의 기록이 이미 있으면 추가 안 됨 */
    public void insertIfAbsent(LocalDate date, UUID memberId, ClientPlatform platform) {
        jdbcClient.sql("""
                        INSERT INTO member_daily_activity (activity_date, member_id, platform)
                        VALUES (:date, :memberId, :platform)
                        ON CONFLICT DO NOTHING
                        """)
                .param("date", date)
                .param("memberId", memberId)
                .param("platform", platform.name())
                .update();
    }

    /** 활동 기록이 시작된 날짜. 기록이 하나도 없으면 빈 값 */
    public Optional<LocalDate> findFirstDate() {
        return jdbcClient.sql("SELECT activity_date FROM member_daily_activity ORDER BY activity_date LIMIT 1")
                .query(LocalDate.class)
                .optional();
    }

    /** from~to의 모든 날짜에 대해 DAU와 MAU(당일 포함 최근 30일)를 계산 */
    public List<ActiveCount> countActive(LocalDate from, LocalDate to) {
        return jdbcClient.sql("""
                        SELECT d.date,
                               (SELECT COUNT(DISTINCT a.member_id) FROM member_daily_activity a
                                WHERE a.activity_date = d.date) AS dau,
                               (SELECT COUNT(DISTINCT a.member_id) FROM member_daily_activity a
                                WHERE a.activity_date BETWEEN d.date - 29 AND d.date) AS mau
                        FROM (SELECT CAST(:from AS date) + n AS date
                              FROM generate_series(0, CAST(:to AS date) - CAST(:from AS date)) AS n) d
                        ORDER BY d.date
                        """)
                .param("from", from)
                .param("to", to)
                .query((rs, rowNum) -> new ActiveCount(
                        rs.getObject("date", LocalDate.class), rs.getLong("dau"), rs.getLong("mau")))
                .list();
    }

    public List<PlatformCount> countActiveByPlatform(LocalDate from, LocalDate to) {
        return jdbcClient.sql("""
                        SELECT activity_date, platform, COUNT(*) AS count
                        FROM member_daily_activity
                        WHERE activity_date BETWEEN :from AND :to
                        GROUP BY activity_date, platform
                        """)
                .param("from", from)
                .param("to", to)
                .query((rs, rowNum) -> new PlatformCount(
                        rs.getObject("activity_date", LocalDate.class),
                        ClientPlatform.valueOf(rs.getString("platform")),
                        rs.getLong("count")))
                .list();
    }

    public record ActiveCount(LocalDate date, long dau, long mau) {
    }

    public record PlatformCount(LocalDate date, ClientPlatform platform, long count) {
    }
}
