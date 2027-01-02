package com.feedbacker.member;

import com.feedbacker.global.outbox.OutboxService;
import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.global.jwt.JwtTokenProvider;
import com.feedbacker.member.dto.AuthResponse;
import com.feedbacker.member.dto.TokenRefreshResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final AcornWalletService acornWalletService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationService emailVerificationService;
    private final AuthTokenService authTokenService;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final WithdrawnMemberService withdrawnMemberService;
    private final OutboxService outboxService;

    /** 1-3 이메일 회원가입 (가입 즉시 로그인) */
    @Transactional
    public LoginResult signUp(String rawEmail, String password, ClientPlatform platform) {
        String email = EmailVerificationService.normalize(rawEmail);

        if (memberRepository.existsByEmail(email) || !emailVerificationService.isVerified(email)) {
            throw new CustomException(HttpStatus.CONFLICT,
                    "이메일 인증이 완료되지 않았거나 이미 존재하는 계정입니다.");
        }
        // 인증 도중에 탈퇴한 경우까지 막기 위해 가입 직전에 한 번 더 확인
        withdrawnMemberService.validateCanSignUp(email, null);

        Member member = memberRepository.save(
                Member.createEmailMember(email, passwordEncoder.encode(password)));
        acornWalletService.createForNewMember(member);
        emailVerificationService.consume(email);
        outboxService.record(new MemberSignedUpEvent(member.getId(), member.getProvider(), platform, Instant.now()));

        return loginResult(member);
    }

    /** 2-1 이메일 로그인 */
    @Transactional
    public LoginResult login(String rawEmail, String password) {
        String email = EmailVerificationService.normalize(rawEmail);

        Member member = memberRepository.findByEmail(email)
                .filter(m -> m.getPassword() != null)          // 카카오 가입자는 비밀번호 없음
                .filter(m -> m.getDeactivatedAt() == null)     // 탈퇴 회원 제외
                .filter(m -> passwordEncoder.matches(password, m.getPassword()))
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED,
                        "이메일 또는 비밀번호가 일치하지 않습니다."));

        return loginResult(member);
    }

    /** 2-2 Access Token 재발급 (Refresh Token은 그대로 유지) */
    @Transactional(readOnly = true)
    public TokenRefreshResponse refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw invalidRefreshToken();
        }

        UUID memberId = jwtTokenProvider.parseRefreshToken(refreshToken)
                .orElseThrow(AuthService::invalidRefreshToken);

        RefreshToken saved = refreshTokenRepository.findByToken(refreshToken)
                .filter(t -> t.getMemberId().equals(memberId))
                .filter(t -> !t.isExpired(LocalDateTime.now()))
                .orElseThrow(AuthService::invalidRefreshToken);

        Member member = memberRepository.findById(saved.getMemberId())
                .filter(m -> m.getDeactivatedAt() == null)
                .orElseThrow(AuthService::invalidRefreshToken);

        return new TokenRefreshResponse(
                jwtTokenProvider.createAccessToken(member.getId()),
                jwtTokenProvider.getAccessTokenExpirationSeconds(),
                member.isProfileCompleted());
    }

    /** 2-3 로그아웃: 서버에 저장된 Refresh Token 삭제 (없어도 성공 처리) */
    @Transactional
    public void logout(String refreshToken) {
        if (StringUtils.hasText(refreshToken)) {
            refreshTokenRepository.deleteByToken(refreshToken);
        }
    }

    private LoginResult loginResult(Member member) {
        AuthTokens tokens = authTokenService.issue(member.getId());
        AuthResponse response = new AuthResponse(
                member.getId(),
                member.getEmail(),
                tokens.accessToken(),
                tokens.accessTokenExpiresIn(),
                member.isProfileCompleted());
        return new LoginResult(response, tokens.refreshToken());
    }

    private static CustomException invalidRefreshToken() {
        return new CustomException(HttpStatus.UNAUTHORIZED,
                "유효하지 않거나 만료된 리프레시 토큰입니다. 다시 로그인해 주세요.");
    }

    /** 컨트롤러로 넘길 결과 (응답 바디 + 쿠키에 넣을 Refresh Token) */
    public record LoginResult(AuthResponse response, String refreshToken) {
    }
}
