package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** 구글 서버 응답: 사용자 정보. sub는 구글 계정마다 고유하고 바뀌지 않는 값 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleUserInfoResponse(
        String sub,
        String email,
        @JsonProperty("email_verified") Boolean emailVerified
) {
    /** 인증된 이메일만 사용 (없거나 인증 전이면 null) */
    public String verifiedEmailOrNull() {
        return Boolean.TRUE.equals(emailVerified) ? email : null;
    }
}
