package com.feedbacker.feedback.objection.in.web;

import com.feedbacker.global.security.CustomUserDetails;
import com.feedbacker.feedback.objection.app.facade.ObjectionFacade;
import com.feedbacker.feedback.objection.in.web.dto.ObjectionResponse;
import com.feedbacker.feedback.objection.in.web.dto.ObjectionSubmitRequest;
import com.feedbacker.feedback.objection.in.web.dto.ObjectionSubmitResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/objections")
@RequiredArgsConstructor
public class ObjectionController {

    private final ObjectionFacade objectionFacade;

    /** 이의제기 신청 */
    @PostMapping
    public ObjectionSubmitResponse submit(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ObjectionSubmitRequest request
    ) {
        UUID objectionId = objectionFacade.submit(
                user.getMemberId(), request.feedbackId(), request.type(), request.reason());
        return new ObjectionSubmitResponse(objectionId);
    }

    /** 내 피드백의 이의제기 조회 */
    @GetMapping
    public ObjectionResponse getMine(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam UUID feedbackId
    ) {
        return ObjectionResponse.from(objectionFacade.getMine(user.getMemberId(), feedbackId));
    }
}
