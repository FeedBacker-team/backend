package com.feedbacker.stats.controller;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.GlobalExceptionHandler;
import com.feedbacker.global.jwt.JwtAuthenticationEntryPoint;
import com.feedbacker.global.jwt.JwtTokenProvider;
import com.feedbacker.global.security.SecurityConfig;
import com.feedbacker.member.AuthProvider;
import com.feedbacker.member.Authority;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberRepository;
import com.feedbacker.stats.domain.dto.DailyActivityStats;
import com.feedbacker.stats.domain.dto.DailySignupStats;
import com.feedbacker.stats.service.ActivityRecorder;
import com.feedbacker.stats.service.ActivityStatsService;
import com.feedbacker.stats.service.AdminStatsService;
import com.feedbacker.stats.service.SignupStatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminStatsController.class)
@ContextConfiguration(classes = {AdminStatsController.class, AdminStatsService.class, GlobalExceptionHandler.class,
        SecurityConfig.class, JwtAuthenticationEntryPoint.class})
@DisplayName("관리자 통계 API")
class AdminStatsHttpTest {

    private static final String SUMMARY = "/api/admin/stats/summary";
    private static final String DAILY = "/api/admin/stats/users/daily";

    @Autowired MockMvc mvc;
    @MockitoBean SignupStatsService signupStats;
    @MockitoBean ActivityStatsService activityStats;
    @MockitoBean JwtTokenProvider tokens;
    @MockitoBean MemberRepository members;
    @MockitoBean ActivityRecorder activityRecorder;

    @BeforeEach
    void setUp() {
        // 조회한 기간의 날짜마다 1행. 마지막 날만 활동이 집계된 상태
        when(signupStats.getDaily(any(), any())).thenAnswer(call -> dates(call.getArgument(0), call.getArgument(1))
                .stream().map(date -> new DailySignupStats(date, 3, Map.of(ClientPlatform.WEB, 3L),
                        Map.of(AuthProvider.KAKAO, 3L), 1, 512)).toList());
        when(activityStats.getDaily(any(), any())).thenAnswer(call -> dates(call.getArgument(0), call.getArgument(1))
                .stream().map(date -> date.equals(call.getArgument(1))
                        ? new DailyActivityStats(date, 48L, Map.of(ClientPlatform.IOS, 48L), null)
                        : new DailyActivityStats(date, null, null, null)).toList());
    }

    private MockHttpServletRequestBuilder getAs(Authority authority, String url) {
        UUID memberId = UUID.randomUUID();
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(memberId);
        when(member.getAuthority()).thenReturn(authority);
        when(tokens.parseAccessToken("valid")).thenReturn(Optional.of(memberId));
        when(members.findById(memberId)).thenReturn(Optional.of(member));
        return get(url).header("Authorization", "Bearer valid");
    }

    private static List<LocalDate> dates(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).toList();
    }

    @Test
    @DisplayName("요약은 오늘 값만 주고, 집계할 수 없는 값은 null로 준다")
    void summary() throws Exception {
        mvc.perform(getAs(Authority.ADMIN, SUMMARY)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.date").isString())
                .andExpect(jsonPath("$.total_members").value(512))
                .andExpect(jsonPath("$.signups").value(3))
                .andExpect(jsonPath("$.withdrawals").value(1))
                .andExpect(jsonPath("$.dau").value(48))
                .andExpect(jsonPath("$.mau").value((Object) null));
    }

    @Test
    @DisplayName("일별 조회는 같은 날짜의 가입 정보와 활동 정보를 합친다")
    void daily() throws Exception {
        mvc.perform(getAs(Authority.ADMIN, DAILY).param("from", "2026-01-01").param("to", "2026-01-02")).andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(2))
                .andExpect(jsonPath("$.days[0].date").value("2026-01-01"))
                .andExpect(jsonPath("$.days[0].signups").value(3))
                .andExpect(jsonPath("$.days[0].dau").value((Object) null))
                .andExpect(jsonPath("$.days[1].date").value("2026-01-02"))
                .andExpect(jsonPath("$.days[1].signups_by_platform.WEB").value(3))
                .andExpect(jsonPath("$.days[1].signups_by_provider.KAKAO").value(3))
                .andExpect(jsonPath("$.days[1].withdrawals").value(1))
                .andExpect(jsonPath("$.days[1].total_members").value(512))
                .andExpect(jsonPath("$.days[1].dau").value(48))
                .andExpect(jsonPath("$.days[1].dau_by_platform.IOS").value(48))
                .andExpect(jsonPath("$.days[1].mau").value((Object) null));
    }

    @Test
    @DisplayName("기간을 생략하면 30일을 조회하고, 정확히 1년까지 허용한다")
    void period() throws Exception {
        mvc.perform(getAs(Authority.ADMIN, DAILY)).andExpect(status().isOk()).andExpect(jsonPath("$.days.length()").value(30));
        mvc.perform(getAs(Authority.ADMIN, DAILY).param("to", "2026-01-30")).andExpect(status().isOk())
                .andExpect(jsonPath("$.days[0].date").value("2026-01-01"));
        mvc.perform(getAs(Authority.ADMIN, DAILY).param("from", "2025-01-30").param("to", "2026-01-30")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "from=2026-01-02&to=2026-01-01",
            "from=2025-01-29&to=2026-01-30",
            "to=9999-01-01",
            "from=abc",
            "to=2026-02-30"
    })
    @DisplayName("잘못된 기간은 400")
    void invalidPeriod(String query) throws Exception {
        mvc.perform(getAs(Authority.ADMIN, DAILY + "?" + query)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(signupStats, activityStats);
    }

    @ParameterizedTest
    @ValueSource(strings = {SUMMARY, DAILY})
    @DisplayName("일반 회원은 403")
    void forbidden(String url) throws Exception {
        mvc.perform(getAs(Authority.USER, url)).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {SUMMARY, DAILY})
    @DisplayName("비로그인은 401")
    void unauthorized(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }
}
