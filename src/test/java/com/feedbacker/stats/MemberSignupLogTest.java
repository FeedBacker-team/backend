package com.feedbacker.stats;

import com.feedbacker.acorn.service.AcornHistoryService;
import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.jwt.JwtTokenProvider;
import com.feedbacker.global.outbox.OutboxRelay;
import com.feedbacker.global.outbox.OutboxService;
import com.feedbacker.member.*;
import com.feedbacker.member.dto.KakaoUserInfoResponse;
import com.feedbacker.stats.domain.MemberSignupLog;
import com.feedbacker.stats.listener.MemberSignupLogListener;
import com.feedbacker.stats.repository.MemberSignupLogRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** 실제 커밋·롤백을 확인하기 위해 테스트 트랜잭션 없이 실행한다 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:member-signup-log;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({AuthService.class, KakaoAuthService.class, WithdrawService.class, WithdrawnMemberService.class,
        AcornWalletService.class, AcornHistoryService.class, MemberSignupLogListener.class,
        OutboxService.class, OutboxRelay.class})
@DisplayName("가입·탈퇴 통계 기록")
class MemberSignupLogTest {

    private static final String EMAIL = "signup@example.com";

    @Autowired AuthService authService;
    @Autowired KakaoAuthService kakaoAuthService;
    @Autowired WithdrawService withdrawService;
    @Autowired MemberRepository members;
    @Autowired MemberSignupLogRepository logs;
    @Autowired JdbcTemplate jdbc;

    @MockitoBean EmailVerificationService emailVerificationService;
    @MockitoBean AuthTokenService authTokenService;
    @MockitoBean JwtTokenProvider jwtTokenProvider;
    @MockitoBean PasswordEncoder passwordEncoder;
    @MockitoBean KakaoClient kakaoClient;

    @BeforeEach
    void setUp() {
        // 탈퇴가 네이티브 SQL로 지우는 테이블 (엔티티가 없어 자동 생성되지 않음)
        jdbc.execute("CREATE TABLE IF NOT EXISTS project_views (project_id uuid, member_id uuid)");
        when(emailVerificationService.isVerified(anyString())).thenReturn(true);
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(authTokenService.issue(any())).thenReturn(new AuthTokens("access", "refresh", 900));
        when(kakaoClient.getUserInfo(any(), any())).thenReturn(new KakaoUserInfoResponse(1234L, null));
    }

    @AfterEach
    void cleanUp() {
        for (String table : new String[]{"member_signup_log", "outbox_event", "withdrawn_member", "acorn_history", "acorn_wallet", "member"}) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("이메일 가입 시 가입일·가입 방식·플랫폼을 남긴다")
    void emailSignUp() {
        authService.signUp(EMAIL, "password", ClientPlatform.IOS);

        assertLog(members.findByEmail(EMAIL).orElseThrow().getId(), AuthProvider.EMAIL, ClientPlatform.IOS);
    }

    @Test
    @DisplayName("카카오는 첫 가입만 기록하고, 다시 로그인해도 기존 기록이 바뀌지 않는다")
    void kakaoSignUpOnlyOnce() {
        kakaoAuthService.login("code", null, ClientPlatform.ANDROID);
        kakaoAuthService.login("code", null, ClientPlatform.WEB);

        UUID id = members.findByProviderAndProviderId(AuthProvider.KAKAO, "1234").orElseThrow().getId();
        assertLog(id, AuthProvider.KAKAO, ClientPlatform.ANDROID);
    }

    @Test
    @DisplayName("가입이 롤백되면 기록도 남지 않는다")
    void rollback() {
        // 토큰 발급은 가입 이벤트 발행 뒤에 실행된다
        when(authTokenService.issue(any())).thenThrow(new IllegalStateException("토큰 발급 실패"));

        assertThatThrownBy(() -> authService.signUp(EMAIL, "password", ClientPlatform.WEB))
                .isInstanceOf(IllegalStateException.class);

        assertThat(members.count()).isZero();
        assertThat(logs.count()).isZero();
    }

    @Test
    @DisplayName("탈퇴하면 회원은 지워지지만 가입 기록은 탈퇴일과 함께 남는다")
    void withdraw() {
        authService.signUp(EMAIL, "password", ClientPlatform.WEB);
        UUID id = members.findByEmail(EMAIL).orElseThrow().getId();

        withdrawService.withdraw(id, "password");

        assertThat(members.existsById(id)).isFalse();
        MemberSignupLog log = logs.findById(id).orElseThrow();
        assertThat(log.getSignupDate()).isNotNull();
        assertThat(log.getWithdrawnDate()).isEqualTo(LocalDate.now(ZoneId.of("Asia/Seoul")));
    }

    private void assertLog(UUID memberId, AuthProvider provider, ClientPlatform platform) {
        assertThat(logs.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getMemberId()).isEqualTo(memberId);
            assertThat(log.getSignupDate()).isEqualTo(LocalDate.now(ZoneId.of("Asia/Seoul")));
            assertThat(log.getWithdrawnDate()).isNull();
            assertThat(log.getProvider()).isEqualTo(provider);
            assertThat(log.getSignupPlatform()).isEqualTo(platform);
        });
    }
}
