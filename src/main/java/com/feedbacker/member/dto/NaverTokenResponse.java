package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** 네이버 서버 응답: 인가 코드 → 네이버 액세스 토큰 (실패하면 error, error_description) */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverTokenResponse(
        @JsonProperty("access_token") String accessToken,
        String error,
        @JsonProperty("error_description") String errorDescription
) {
}
