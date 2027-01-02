package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

/** 3-2 구글, 3-3 네이버 로그인 / 자동 가입 응답 (3-1 카카오와 같은 형식) */
public record SocialAuthResponse(
        @JsonProperty("user_id") UUID userId,
        String email,
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("is_new_user") boolean newUser,
        @JsonProperty("is_profile_completed") boolean profileCompleted
) {
}
