package com.feedbacker.stats.repository;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.AuthProvider;
import com.feedbacker.stats.domain.MemberSignupLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MemberSignupLogRepository extends JpaRepository<MemberSignupLog, UUID> {

    /** 탈퇴일 기록. 조회 없이 바로 UPDATE (수정된 행의 수를 반환해서 0이면 가입 기록 없는 것) */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE MemberSignupLog l SET l.withdrawnDate = :date WHERE l.memberId = :memberId")
    int markWithdrawn(@Param("memberId") UUID memberId, @Param("date") LocalDate date);

    @Query("""
            SELECT l.signupDate AS date, l.provider AS provider, l.signupPlatform AS platform, COUNT(l) AS count
            FROM MemberSignupLog l
            WHERE l.signupDate BETWEEN :from AND :to
            GROUP BY l.signupDate, l.provider, l.signupPlatform
            """)
    List<SignupCount> countSignups(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            SELECT l.withdrawnDate AS date, COUNT(l) AS count
            FROM MemberSignupLog l
            WHERE l.withdrawnDate BETWEEN :from AND :to
            GROUP BY l.withdrawnDate
            """)
    List<WithdrawalCount> countWithdrawals(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /** date가 시작되는 시점의 회원 수 (date 당일의 가입·탈퇴는 반영하지 않음) */
    @Query("""
            SELECT COUNT(l) FROM MemberSignupLog l
            WHERE l.signupDate < :date AND (l.withdrawnDate IS NULL OR l.withdrawnDate >= :date)
            """)
    long countMembersBefore(@Param("date") LocalDate date);

    interface SignupCount {
        LocalDate getDate();
        AuthProvider getProvider();
        ClientPlatform getPlatform();
        long getCount();
    }

    interface WithdrawalCount {
        LocalDate getDate();
        long getCount();
    }
}
