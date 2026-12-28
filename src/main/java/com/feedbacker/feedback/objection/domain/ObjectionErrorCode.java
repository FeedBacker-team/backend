package com.feedbacker.feedback.objection.domain;

import com.feedbacker.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ObjectionErrorCode implements ErrorCode {

    OBJECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "이의제기를 찾을 수 없습니다."),
    OBJECTION_ACCESS_DENIED(HttpStatus.FORBIDDEN, "이 이의제기에 접근할 권한이 없습니다."),
    OBJECTION_ALREADY_SUBMITTED(HttpStatus.CONFLICT, "이미 이의제기를 신청한 피드백입니다."),
    OBJECTION_ALREADY_PROCESSED(HttpStatus.CONFLICT, "이미 처리된 이의제기입니다."),
    OBJECTION_TYPE_REQUIRED(HttpStatus.BAD_REQUEST, "이의제기 유형은 필수입니다."),
    OBJECTION_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "이의제기 사유는 공백일 수 없습니다."),
    OBJECTION_REJECT_NOTE_REQUIRED(HttpStatus.BAD_REQUEST, "이의제기를 기각할 때는 사유를 입력해야 합니다.");

    private final HttpStatus status;
    private final String message;

    @Override
    public String getCode() {
        return name();
    }
}
