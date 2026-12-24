package com.feedbacker.global.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.util.Locale;

/** 요청을 보낸 클라이언트 종류 */
@Slf4j
public enum ClientPlatform {
    WEB, IOS, ANDROID;

    public static final String HEADER = "X-Client-Platform";

    public static ClientPlatform fromHeader(String value) {
        // 헤더가 없으면 WEB으로 처리
        if (!StringUtils.hasText(value)) {
            return WEB;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return WEB; //모르는 값은 WEB으로 처리
        }
    }
}
