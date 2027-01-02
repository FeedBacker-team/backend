package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.dto.NaverUserInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NaverAuthService {

    private final NaverClient naverClient;
    private final SocialAuthService socialAuthService;

    /** 3-3 네이버 로그인 (처음이면 자동 가입) */
    public SocialAuthService.SocialLoginResult login(
            String authorizationCode, String state, ClientPlatform platform) {
        NaverUserInfoResponse.Profile profile = naverClient.getUserInfo(authorizationCode, state);
        return socialAuthService.login(AuthProvider.NAVER, profile.id(), profile.emailOrNull(), platform);
    }
}
