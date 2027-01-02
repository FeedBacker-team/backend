package com.feedbacker.member;

import com.feedbacker.acorn.service.AcornHistoryService;
import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.dto.NaverUserInfoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** 네이버 서버는 가짜로 바꿔서, 가입·로그인 규칙만 확인한다 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:naver-auth;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({NaverAuthService.class, SocialAuthService.class, WithdrawnMemberService.class, AcornWalletService.class, AcornHistoryService.class})
@DisplayName("3-3 네이버 로그인")
class NaverAuthServiceTest {

    @Autowired NaverAuthService naverAuthService;
    @Autowired WithdrawnMemberService withdrawnMemberService;
    @Autowired MemberRepository members;

    @MockitoBean NaverClient naverClient;
    @MockitoBean AuthTokenService authTokenService;

    @BeforeEach
    void setUp() {
        when(authTokenService.issue(any())).thenReturn(new AuthTokens("access", "refresh", 900));
        naverReturns("User@Gmail.com");
    }

    @Test
    @DisplayName("처음이면 가입되고, 다시 로그인하면 같은 회원이다")
    void signUpThenLogin() {
        var first = login();
        var second = login();

        assertThat(first.newUser()).isTrue();
        assertThat(first.email()).isEqualTo("user@gmail.com");
        assertThat(first.profileCompleted()).isFalse();
        assertThat(second.newUser()).isFalse();
        assertThat(second.userId()).isEqualTo(first.userId());
    }

    @Test
    @DisplayName("같은 이메일로 이미 이메일 가입했으면 409")
    void emailMemberExists() {
        members.save(Member.createEmailMember("user@gmail.com", "encoded"));

        assertConflict("이미 이메일로 가입된 계정입니다. 이메일로 로그인해 주세요.");
    }

    @Test
    @DisplayName("같은 이메일로 이미 카카오 가입했으면 카카오로 안내한다")
    void kakaoMemberExists() {
        members.save(Member.createKakaoMember("1234", "user@gmail.com"));

        assertConflict("이미 카카오로 가입된 계정입니다. 카카오로 로그인해 주세요.");
    }

    @Test
    @DisplayName("탈퇴 후 30일이 지나지 않은 이메일이면 409")
    void withdrawnRecently() {
        withdrawnMemberService.record("user@gmail.com", null);

        assertConflict("탈퇴 후 30일");
    }

    @Test
    @DisplayName("같은 이메일로 이미 구글 가입했으면 구글로 안내한다")
    void googleMemberExists() {
        members.save(Member.createSocialMember(AuthProvider.GOOGLE, "google-1", "user@gmail.com"));

        assertConflict("이미 구글로 가입된 계정입니다. 구글로 로그인해 주세요.");
    }

    @Test
    @DisplayName("이메일 제공에 동의하지 않아도 가입된다")
    void withoutEmail() {
        naverReturns(null);

        assertThat(login().email()).isNull();
    }

    private com.feedbacker.member.dto.SocialAuthResponse login() {
        return naverAuthService.login("code", "state", ClientPlatform.WEB).response();
    }

    private void naverReturns(String email) {
        when(naverClient.getUserInfo(any(), any())).thenReturn(new NaverUserInfoResponse.Profile("naver-1", email));
    }

    private void assertConflict(String message) {
        assertThatThrownBy(this::login)
                .isInstanceOfSatisfying(CustomException.class, e -> assertThat(e.getStatus().value()).isEqualTo(409))
                .hasMessageContaining(message);
    }
}
