package com.feedbacker.global.jwt;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.Authority;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberRepository;
import com.feedbacker.stats.service.ActivityRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("인증 필터의 회원 활동 기록")
class JwtAuthenticationFilterActivityTest {

    private final JwtTokenProvider tokens = mock(JwtTokenProvider.class);
    private final MemberRepository members = mock(MemberRepository.class);
    private final ActivityRecorder recorder = mock(ActivityRecorder.class);
    private final UUID memberId = UUID.randomUUID();
    private final Member member = mock(Member.class);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @EnumSource(Authority.class)
    @DisplayName("관리자를 포함해 인증된 회원은 플랫폼과 함께 기록한다")
    void authenticated(Authority authority) throws Exception {
        givenMember(authority, false);
        request("Bearer valid");
        verify(recorder).record(memberId, ClientPlatform.IOS);
    }

    @Test
    @DisplayName("정지 중인 회원은 기록하지 않는다")
    void banned() throws Exception {
        givenMember(Authority.USER, true);
        request("Bearer valid");
        verifyNoInteractions(recorder);
    }

    @Test
    @DisplayName("토큰이 없거나 잘못되면 기록하지 않는다")
    void anonymous() throws Exception {
        when(tokens.parseAccessToken("invalid")).thenReturn(Optional.empty());
        request(null);
        request("Bearer invalid");
        verifyNoInteractions(recorder);
    }

    private void givenMember(Authority authority, boolean banned) {
        when(tokens.parseAccessToken("valid")).thenReturn(Optional.of(memberId));
        when(members.findById(memberId)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(memberId);
        when(member.getAuthority()).thenReturn(authority);
        when(member.isBanned(any())).thenReturn(banned);
    }

    private void request(String authorization) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        request.addHeader(ClientPlatform.HEADER, "IOS");
        MockFilterChain chain = new MockFilterChain();
        new JwtAuthenticationFilter(tokens, members, recorder)
                .doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).as("원래 요청은 계속 처리된다").isNotNull();
    }
}
