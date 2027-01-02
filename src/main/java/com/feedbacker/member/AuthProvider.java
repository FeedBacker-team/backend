package com.feedbacker.member;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 가입 방식 */
@Getter
@RequiredArgsConstructor
public enum AuthProvider {
    EMAIL("이메일"),
    KAKAO("카카오"),
    GOOGLE("구글"),
    NAVER("네이버");

    /** 안내 메시지에 쓰는 한글 이름 */
    private final String label;

    /** 같은 이메일로 이미 가입한 계정이 있을 때의 안내 */
    public String alreadySignedUpMessage() {
        return "이미 " + label + "로 가입된 계정입니다. " + label + "로 로그인해 주세요.";
    }
}
