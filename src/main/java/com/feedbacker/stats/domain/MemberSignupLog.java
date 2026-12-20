package com.feedbacker.stats.domain;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.AuthProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * 가입·탈퇴 통계용 기록 (회원당 1행).
 * 회원이 탈퇴해도 과거 통계가 바뀌지 않도록 Member를 참조하지 않고 행도 지우지 않는다
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "member_signup_log")
public class MemberSignupLog {

    @Id
    @Column(name = "member_id", columnDefinition = "uuid")
    private UUID memberId;

    /** 가입일 (KST) */
    @Column(name = "signup_date", nullable = false, updatable = false)
    private LocalDate signupDate;

    /** 탈퇴일 (KST). 탈퇴하지 않았으면 null */
    @Column(name = "withdrawn_date")
    private LocalDate withdrawnDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private AuthProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(name = "signup_platform", nullable = false, updatable = false, length = 10)
    private ClientPlatform signupPlatform;

    private MemberSignupLog(UUID memberId, LocalDate signupDate, AuthProvider provider, ClientPlatform signupPlatform) {
        this.memberId = memberId;
        this.signupDate = signupDate;
        this.provider = provider;
        this.signupPlatform = signupPlatform;
    }

    public static MemberSignupLog of(UUID memberId, LocalDate signupDate,
                                     AuthProvider provider, ClientPlatform signupPlatform) {
        return new MemberSignupLog(memberId, signupDate, provider, signupPlatform);
    }
}
