package com.feedbacker.member;

import com.feedbacker.global.common.ClientPlatform;
import com.feedbacker.member.dto.GoogleUserInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GoogleAuthService {

    private final GoogleClient googleClient;
    private final SocialAuthService socialAuthService;

    /** 3-2 구글 로그인 (처음이면 자동 가입) */
    public SocialAuthService.SocialLoginResult login(
            String authorizationCode, String redirectUri, ClientPlatform platform) {
        GoogleUserInfoResponse userInfo = googleClient.getUserInfo(authorizationCode, redirectUri);
        return socialAuthService.login(
                AuthProvider.GOOGLE, userInfo.sub(), userInfo.verifiedEmailOrNull(), platform);
    }
}
