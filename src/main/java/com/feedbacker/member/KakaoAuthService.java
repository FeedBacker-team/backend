package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.dto.KakaoAuthResponse;
import com.feedbacker.member.dto.KakaoUserInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class KakaoAuthService {

    private final KakaoClient kakaoClient;
    private final MemberRepository memberRepository;
    private final AcornWalletService acornWalletService;
    private final AuthTokenService authTokenService;
    private final WithdrawnMemberService withdrawnMemberService;
    private final ApplicationEventPublisher eventPublisher;

    /** 3-1 카카오 로그인 (처음이면 자동 가입) */
    @Transactional
    public KakaoLoginResult login(String authorizationCode, String redirectUri, ClientPlatform platform) {
        KakaoUserInfoResponse userInfo = kakaoClient.getUserInfo(authorizationCode, redirectUri);
        String kakaoId = String.valueOf(userInfo.id());

        Optional<Member> existing = memberRepository.findByProviderAndProviderId(AuthProvider.KAKAO, kakaoId);
        boolean newUser = existing.isEmpty();
        Member member = existing.orElseGet(() -> signUp(kakaoId, userInfo.verifiedEmailOrNull(), platform));

        if (member.getDeactivatedAt() != null) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "카카오 인증에 실패했습니다. 다시 시도해 주세요.");
        }

        AuthTokens tokens = authTokenService.issue(member.getId());
        KakaoAuthResponse response = new KakaoAuthResponse(
                member.getId(),
                member.getEmail(),
                tokens.accessToken(),
                tokens.accessTokenExpiresIn(),
                newUser,
                member.isProfileCompleted());
        return new KakaoLoginResult(response, tokens.refreshToken());
    }

    private Member signUp(String kakaoId, String email, ClientPlatform platform) {
        // 탈퇴 후 30일이 지나지 않은 카카오 계정·이메일이면 막음
        withdrawnMemberService.validateCanSignUp(email, kakaoId);
        // 같은 이메일로 이미 이메일 가입한 계정이 있으면 막음 (계정 자동 연결은 하지 않음)
        if (email != null) {
            memberRepository.findByEmail(email).ifPresent(member -> {
                throw new CustomException(HttpStatus.CONFLICT, member.getProvider().alreadySignedUpMessage());
            });
        }
        Member member = memberRepository.save(Member.createKakaoMember(kakaoId, email));
        acornWalletService.createForNewMember(member);
        eventPublisher.publishEvent(new MemberSignedUpEvent(member.getId(), member.getProvider(), platform));
        return member;
    }

    public record KakaoLoginResult(KakaoAuthResponse response, String refreshToken) {
    }
}
