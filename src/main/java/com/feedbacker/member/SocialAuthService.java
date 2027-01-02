package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.dto.SocialAuthResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** 구글·네이버 공통 로그인 처리 (소셜 서버에서 사용자 정보를 받은 뒤의 단계) */
@Service
@RequiredArgsConstructor
public class SocialAuthService {

    private final MemberRepository memberRepository;
    private final AcornWalletService acornWalletService;
    private final AuthTokenService authTokenService;
    private final WithdrawnMemberService withdrawnMemberService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 가입한 회원이면 로그인, 처음이면 자동 가입.
     * providerId는 소셜 계정마다 고유한 값, email은 없으면 null
     */
    @Transactional
    public SocialLoginResult login(AuthProvider provider, String providerId, String email, ClientPlatform platform) {
        Optional<Member> existing = memberRepository.findByProviderAndProviderId(provider, providerId);
        boolean newUser = existing.isEmpty();
        Member member = existing.orElseGet(() -> signUp(provider, providerId, email, platform));

        if (member.getDeactivatedAt() != null) {
            throw new CustomException(HttpStatus.UNAUTHORIZED,
                    provider.getLabel() + " 인증에 실패했습니다. 다시 시도해 주세요.");
        }

        AuthTokens tokens = authTokenService.issue(member.getId());
        SocialAuthResponse response = new SocialAuthResponse(
                member.getId(),
                member.getEmail(),
                tokens.accessToken(),
                tokens.accessTokenExpiresIn(),
                newUser,
                member.isProfileCompleted());
        return new SocialLoginResult(response, tokens.refreshToken());
    }

    private Member signUp(AuthProvider provider, String providerId, String rawEmail, ClientPlatform platform) {
        // 이메일 가입과 같은 기준(소문자)으로 맞춰야 중복 가입을 막을 수 있음
        String email = rawEmail == null ? null : EmailVerificationService.normalize(rawEmail);
        // 탈퇴 후 30일이 지나지 않은 이메일이면 막음
        withdrawnMemberService.validateCanSignUp(email, null);
        // 같은 이메일로 이미 가입한 계정이 있으면 막음 (계정 자동 연결은 하지 않음)
        if (email != null) {
            memberRepository.findByEmail(email).ifPresent(member -> {
                throw new CustomException(HttpStatus.CONFLICT, member.getProvider().alreadySignedUpMessage());
            });
        }
        Member member = memberRepository.save(Member.createSocialMember(provider, providerId, email));
        acornWalletService.createForNewMember(member);
        eventPublisher.publishEvent(new MemberSignedUpEvent(member.getId(), member.getProvider(), platform));
        return member;
    }

    public record SocialLoginResult(SocialAuthResponse response, String refreshToken) {
    }
}
