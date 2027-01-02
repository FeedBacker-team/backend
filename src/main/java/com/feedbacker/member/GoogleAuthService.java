package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.dto.GoogleUserInfoResponse;
import com.feedbacker.member.dto.SocialAuthResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GoogleAuthService {

    private final GoogleClient googleClient;
    private final MemberRepository memberRepository;
    private final AcornWalletService acornWalletService;
    private final AuthTokenService authTokenService;
    private final WithdrawnMemberService withdrawnMemberService;
    private final ApplicationEventPublisher eventPublisher;

    /** 3-2 구글 로그인 (처음이면 자동 가입) */
    @Transactional
    public GoogleLoginResult login(String authorizationCode, String redirectUri, ClientPlatform platform) {
        GoogleUserInfoResponse userInfo = googleClient.getUserInfo(authorizationCode, redirectUri);
        String googleId = userInfo.sub();

        Optional<Member> existing = memberRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, googleId);
        boolean newUser = existing.isEmpty();
        Member member = existing.orElseGet(() -> signUp(googleId, userInfo.verifiedEmailOrNull(), platform));

        if (member.getDeactivatedAt() != null) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "구글 인증에 실패했습니다. 다시 시도해 주세요.");
        }

        AuthTokens tokens = authTokenService.issue(member.getId());
        SocialAuthResponse response = new SocialAuthResponse(
                member.getId(),
                member.getEmail(),
                tokens.accessToken(),
                tokens.accessTokenExpiresIn(),
                newUser,
                member.isProfileCompleted());
        return new GoogleLoginResult(response, tokens.refreshToken());
    }

    private Member signUp(String googleId, String rawEmail, ClientPlatform platform) {
        // 이메일 가입과 같은 기준(소문자)으로 맞춰야 중복 가입을 막을 수 있음
        String email = rawEmail == null ? null : EmailVerificationService.normalize(rawEmail);
        // 탈퇴 후 30일이 지나지 않은 이메일이면 막음
        withdrawnMemberService.validateCanSignUp(email, null);
        // 같은 이메일로 이미 가입한 계정이 있으면 막음 (계정 자동 연결은 하지 않음)
        if (email != null) {
            memberRepository.findByEmail(email).ifPresent(member -> {
                throw alreadySignedUp(member.getProvider());
            });
        }
        Member member = memberRepository.save(Member.createGoogleMember(googleId, email));
        acornWalletService.createForNewMember(member);
        eventPublisher.publishEvent(new MemberSignedUpEvent(member.getId(), member.getProvider(), platform));
        return member;
    }

    private static CustomException alreadySignedUp(AuthProvider provider) {
        String message = switch (provider) {
            case EMAIL -> "이미 이메일로 가입된 계정입니다. 이메일로 로그인해 주세요.";
            case KAKAO -> "이미 카카오로 가입된 계정입니다. 카카오로 로그인해 주세요.";
            case GOOGLE -> "이미 구글로 가입된 계정입니다. 구글로 로그인해 주세요.";
        };
        return new CustomException(HttpStatus.CONFLICT, message);
    }

    public record GoogleLoginResult(SocialAuthResponse response, String refreshToken) {
    }
}
