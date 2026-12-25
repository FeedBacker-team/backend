package com.feedbacker.stats;

import com.feedbacker.acorn.service.AcornHistoryService;
import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.jwt.JwtTokenProvider;
import com.feedbacker.global.outbox.OutboxRelay;
import com.feedbacker.global.outbox.OutboxService;
import com.feedbacker.member.*;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/** 가입·탈퇴 통계가 아웃박스로 전달되는지. 실제 커밋·롤백을 확인하기 위해 테스트 트랜잭션 없이 실행한다 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:member-stats-outbox;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({AuthService.class, WithdrawService.class, WithdrawnMemberService.class,
        AcornWalletService.class, AcornHistoryService.class,
        OutboxService.class, OutboxRelay.class, MemberSignupLogListener.class})
@DisplayName("가입·탈퇴 통계 아웃박스 전달")
class MemberStatsOutboxTest {

    private static final String EMAIL = "outbox@example.com";
    private static final int MAX_ATTEMPTS = 10;

    @Autowired AuthService authService;
    @Autowired WithdrawService withdrawService;
    @Autowired OutboxService outboxService;
    @Autowired MemberRepository members;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean MemberSignupLogRepository logs;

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
    }

    @AfterEach
    void cleanUp() {
        reset(logs);
        for (String table : new String[]{"member_signup_log", "outbox_event", "withdrawn_member", "acorn_history", "acorn_wallet", "member"}) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("전달에 성공하면 아웃박스가 비워진다")
    void relayed() {
        UUID id = signUp();
        withdrawService.withdraw(id, "password");

        assertThat(logs.findById(id)).hasValueSatisfying(log ->
                assertThat(log.getWithdrawnDate()).isEqualTo(LocalDate.now(ZoneId.of("Asia/Seoul"))));
        assertThat(outboxCount()).isZero();
    }

    @Test
    @DisplayName("가입 통계 저장이 실패해도 가입은 유지되고, 실패 횟수와 함께 남아 재전달된다")
    void signupRetried() {
        doThrow(new IllegalStateException("통계 저장 실패")).when(logs).save(any());

        UUID id = signUp();

        assertThat(members.existsById(id)).isTrue();
        assertThat(logs.count()).isZero();
        assertThat(jdbc.queryForMap("SELECT attempts, last_error FROM outbox_event"))
                .containsEntry("ATTEMPTS", 1)
                .hasEntrySatisfying("LAST_ERROR", e -> assertThat((String) e).contains("통계 저장 실패"));

        reset(logs);
        retryAll();

        assertThat(logs.findById(id)).isPresent();
        assertThat(outboxCount()).isZero();
    }

    @Test
    @DisplayName("탈퇴 통계 저장이 실패해도 탈퇴는 유지되고, 이벤트가 남는다")
    void withdrawalKeptOnStatsFailure() {
        UUID id = signUp();
        doThrow(new IllegalStateException("통계 저장 실패")).when(logs).markWithdrawn(any(), any());

        withdrawService.withdraw(id, "password");

        assertThat(members.existsById(id)).isFalse();
        assertThat(outboxCount()).isOne();
    }

    @Test
    @DisplayName("가입 이벤트가 전달되기 전에 탈퇴하면, 탈퇴도 재시도돼 가입 다음에 기록된다")
    void withdrawalBeforeSignupRelayed() {
        doThrow(new IllegalStateException("통계 저장 실패")).when(logs).save(any());
        UUID id = signUp();

        withdrawService.withdraw(id, "password");
        assertThat(outboxCount()).isEqualTo(2); // 가입 기록이 없어 탈퇴 전달도 실패

        reset(logs);
        retryAll();

        assertThat(logs.findById(id)).hasValueSatisfying(log -> {
            assertThat(log.getSignupDate()).isNotNull();
            assertThat(log.getWithdrawnDate()).isNotNull();
        });
        assertThat(outboxCount()).isZero();
    }

    @Test
    @DisplayName("최대 횟수까지 실패하면 재시도 대상에서 빠지고 행은 남는다")
    void stopsAfterMaxAttempts() {
        doThrow(new IllegalStateException("통계 저장 실패")).when(logs).save(any());
        signUp(); // 1회 실패

        for (int i = 1; i < MAX_ATTEMPTS + 3; i++) {
            retryAll();
        }

        assertThat(jdbc.queryForObject("SELECT attempts FROM outbox_event", Integer.class)).isEqualTo(MAX_ATTEMPTS);
        assertThat(retryableIds()).isEmpty();
    }

    @Test
    @DisplayName("이미 전달된 이벤트를 다시 전달해도 아무 일도 없다")
    void relayTwice() {
        doThrow(new IllegalStateException("통계 저장 실패")).when(logs).save(any());
        signUp();
        List<Long> ids = retryableIds();
        reset(logs);

        outboxService.relay(ids.getFirst());
        outboxService.relay(ids.getFirst());

        assertThat(logs.count()).isOne();
        assertThat(outboxCount()).isZero();
    }

    private UUID signUp() {
        authService.signUp(EMAIL, "password", ClientPlatform.IOS);
        return members.findByEmail(EMAIL).orElseThrow().getId();
    }

    /** 스케줄러와 같은 방식으로 재전달 (스케줄러는 1분 지난 행만 보므로 기준 시각을 미래로 둔다) */
    private void retryAll() {
        for (Long id : retryableIds()) {
            try {
                outboxService.relay(id);
            } catch (Exception e) {
                outboxService.recordFailure(id, e);
            }
        }
    }

    private List<Long> retryableIds() {
        return outboxService.findRetryableIds(Instant.now().plusSeconds(60), MAX_ATTEMPTS, 100);
    }

    private long outboxCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event", Long.class);
    }
}
