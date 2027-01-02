package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 4-2 기본 프로필 설정 요청.
 * role, interests, links는 문자열로 받아 서비스에서 검증 (명세의 에러 메시지를 그대로 주기 위함)
 */
public record ProfileUpdateRequest(
        // 이미지 업로드 API가 돌려준 path (예: images/uuid.png). 미등록이면 생략
        @JsonProperty("profile_image_path")
        @Size(max = 512, message = "프로필 이미지 경로가 너무 깁니다.")
        @Pattern(regexp = "^images/[A-Za-z0-9-]+\\.(jpg|jpeg|png|gif|webp)$",
                message = "프로필 이미지 경로가 올바르지 않습니다.")
        String profileImagePath,

        @NotBlank(message = "닉네임은 10자 이내로 입력해 주세요.")
        @Pattern(regexp = "^\\S{1,10}$", message = "닉네임은 10자 이내로 입력해 주세요.")
        String nickname,

        @NotBlank(message = "직군을 올바르게 선택해 주세요.")
        String role,

        // 자기소개 (선택, 100자 이내)
        @Size(max = 100, message = "자기소개는 100자 이내로 입력해 주세요.")
        String bio,

        // 소개 링크 (선택, 최대 3개). 안 보내면 intro_link를 대신 사용
        List<LinkRequest> links,

        // ⚠️ 대체 예정: links로 옮기는 중. 프론트가 links로 바꿀 때까지만 받음
        @JsonProperty("intro_link")
        @Size(max = 512, message = "소개 링크가 너무 깁니다.")
        @Pattern(regexp = "^https?://\\S+$", message = "소개 링크는 http:// 또는 https://로 시작하는 URL이어야 합니다.")
        String introLink,

        List<String> interests
) {
        /** 링크 1개. type: GITHUB, BLOG, PORTFOLIO, INSTAGRAM, LINKEDIN, ETC */
        public record LinkRequest(String type, String url) {
        }
}
