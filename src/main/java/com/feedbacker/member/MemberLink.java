package com.feedbacker.member;

/**
 * 프로필 소개 링크 1개.
 * member.links 칸에 JSON 배열로 저장된다 (예: [{"type":"GITHUB","url":"https://github.com/..."}])
 */
public record MemberLink(Type type, String url) {

	/** 한 사람이 등록할 수 있는 링크 수 */
	public static final int MAX_COUNT = 3;

	/** 링크 종류 (같은 종류를 여러 개 등록할 수 있음) */
	public enum Type {
		GITHUB, BLOG, PORTFOLIO, INSTAGRAM, LINKEDIN, ETC
	}
}
