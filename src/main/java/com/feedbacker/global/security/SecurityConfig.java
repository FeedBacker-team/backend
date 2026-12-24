package com.feedbacker.global.security;

import com.feedbacker.global.jwt.JwtAuthenticationEntryPoint;
import com.feedbacker.global.jwt.JwtAuthenticationFilter;
import com.feedbacker.global.jwt.JwtTokenProvider;
import com.feedbacker.member.MemberRepository;
import com.feedbacker.stats.service.ActivityRecorder;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final MemberRepository memberRepository;
    private final ActivityRecorder activityRecorder;

    @Value("${cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            response.getWriter().write("{\"message\": \"접근 권한이 없습니다.\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Swagger UI / OpenAPI 문서는 로그인 없이 접근 허용
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        // Render 헬스 체크는 로그인 없이 접근 허용
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // 인증 API (인증번호, 가입, 로그인, 재발급, 로그아웃, 카카오)
                        .requestMatchers("/api/auth/**").permitAll()
                        // 닉네임 중복 확인 (로그인 전/후 모두 가능)
                        .requestMatchers(HttpMethod.GET, "/api/users/check-nickname").permitAll()
                        // 내 프로젝트 목록은 로그인 필수 (아래 공개 규칙보다 먼저 와야 함)
                        .requestMatchers(HttpMethod.GET, "/api/users/me/projects").authenticated()
                        // 내 프로필 조회는 로그인 필수 (아래 공개 규칙보다 먼저 와야 함)
                        .requestMatchers(HttpMethod.GET, "/api/users/me/profile").authenticated()
                        // 다른 사용자 프로필은 비로그인 열람 가능
                        .requestMatchers(HttpMethod.GET, "/api/users/{userId}/profile").permitAll()
                        // 프로젝트 목록·상세는 비로그인 열람 가능
                        .requestMatchers(HttpMethod.GET, "/api/projects/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/projects/{projectId}/views").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tags").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/feedback-posts").permitAll()
                        // 내 모집글 목록은 로그인 필수 (아래 상세 공개 규칙보다 먼저 와야 함)
                        .requestMatchers(HttpMethod.GET, "/api/feedback-posts/mine").authenticated()
                        // 모집글 상세는 비로그인 열람 가능
                        .requestMatchers(HttpMethod.GET, "/api/feedback-posts/{feedbackPostId}").permitAll()
                        // 관리자 API는 ADMIN 권한 필수
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()

                )
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider, memberRepository, activityRecorder),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true); // 쿠키(Refresh Token) 주고받기 허용
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
