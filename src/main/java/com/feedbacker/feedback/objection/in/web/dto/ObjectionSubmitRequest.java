package com.feedbacker.feedback.objection.in.web.dto;

import com.feedbacker.feedback.objection.domain.ObjectionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ObjectionSubmitRequest(

        @NotNull(message = "이의제기할 피드백 id는 필수입니다.")
        UUID feedbackId,

        @NotNull(message = "이의제기 유형은 필수입니다.")
        ObjectionType type,

        @NotBlank(message = "이의제기 사유는 공백일 수 없습니다.")
        String reason
) {
}
