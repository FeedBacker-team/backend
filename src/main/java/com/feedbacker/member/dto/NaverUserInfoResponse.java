package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.util.StringUtils;

/** 네이버 서버 응답: 사용자 정보 (실제 값은 response 안에 들어 있음) */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverUserInfoResponse(
        @JsonProperty("resultcode") String resultCode,
        @JsonProperty("response") Profile profile
) {
    /** id는 네이버 계정마다 고유한 값 (네이버 아이디가 아님) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Profile(String id, String email) {

        public String emailOrNull() {
            return StringUtils.hasText(email) ? email : null;
        }
    }
}
