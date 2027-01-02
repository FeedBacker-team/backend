package com.feedbacker.member.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberLink;
import com.feedbacker.member.Role;
import com.feedbacker.project.domain.ProjectTag;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** 4-3 다른 사용자 프로필 조회 응답 (이메일 등 개인정보는 넣지 않음) */
public record PublicProfileResponse(
		@JsonProperty("user_id") UUID userId,
		String nickname,
		@JsonProperty("profile_image_url") String profileImageUrl,
		Role role,
		String bio,
		List<MemberLink> links,
		List<ProjectTag> interests,
		BigDecimal humidity
) {
	public static PublicProfileResponse from(Member member, String profileImageUrl) {
		return new PublicProfileResponse(
				member.getId(),
				member.getNickname(),
				profileImageUrl,
				member.getRole(),
				member.getBio(),
				member.getLinks(),
				member.getInterests(),
				member.getHumidity());
	}
}
