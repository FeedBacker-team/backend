package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberLink;
import com.feedbacker.member.Role;
import com.feedbacker.project.domain.ProjectTag;

import java.util.List;
import java.util.UUID;

/** 4-2 기본 프로필 설정 응답 */
public record ProfileUpdateResponse(
        @JsonProperty("user_id") UUID userId,
        @JsonProperty("profile_image_url") String profileImageUrl,
        String nickname,
        Role role,
        String bio,
        List<MemberLink> links,
        // ⚠️ 대체 예정: 첫 번째 링크와 같은 값. 프론트가 links로 바꿀 때까지만 내려줌
        @JsonProperty("intro_link") String introLink,
        List<ProjectTag> interests,
        @JsonProperty("is_profile_completed") boolean profileCompleted
) {
    public static ProfileUpdateResponse from(Member member, String profileImageUrl) {
        return new ProfileUpdateResponse(
                member.getId(),
                profileImageUrl,
                member.getNickname(),
                member.getRole(),
                member.getBio(),
                member.getLinks(),
                member.getPortfolioLink(),
                member.getInterests(),
                member.isProfileCompleted());
    }
}
