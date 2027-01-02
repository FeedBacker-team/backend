package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** 3-3 네이버 로그인 요청 */
public record NaverLoginRequest(
        @JsonProperty("authorization_code")
        @NotBlank(message = "네이버 인가 코드가 누락되었습니다.")
        String authorizationCode,

        // 네이버 로그인 창을 열 때 쓴 state (콜백 주소로 그대로 돌아온 값)
        @NotBlank(message = "네이버 로그인 state 값이 누락되었습니다.")
        String state
) {
}
