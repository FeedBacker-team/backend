package com.feedbacker.feedback.objection.in.web;

import com.feedbacker.global.security.CustomUserDetails;
import com.feedbacker.feedback.objection.app.facade.AdminObjectionFacade;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.in.web.dto.AdminObjectionListResponse;
import com.feedbacker.feedback.objection.in.web.dto.AdminObjectionDetailResponse;
import com.feedbacker.feedback.objection.in.web.dto.ObjectionReviewRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/objections")
@RequiredArgsConstructor
public class AdminObjectionController {

    private final AdminObjectionFacade adminObjectionFacade;

    /** 이의제기 목록 (status 미지정 시 전체, 최신순) */
    @GetMapping
    public AdminObjectionListResponse getObjections(
            @RequestParam(required = false) ObjectionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return AdminObjectionListResponse.from(adminObjectionFacade.getObjections(status, page, size));
    }

    /** 이의제기 상세 */
    @GetMapping("/{objectionId}")
    public AdminObjectionDetailResponse getObjection(@PathVariable UUID objectionId) {
        return AdminObjectionDetailResponse.from(adminObjectionFacade.getObjectionDetail(objectionId));
    }

    /** 이의제기 인용 */
    @PostMapping("/{objectionId}/acceptance")
    public void accept(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable UUID objectionId,
            @Valid @RequestBody(required = false) ObjectionReviewRequest request
    ) {
        adminObjectionFacade.accept(admin.getMemberId(), objectionId, noteOf(request));
    }

    /** 기각 (거절 확정, 사유 필수) */
    @PostMapping("/{objectionId}/rejection")
    public void reject(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable UUID objectionId,
            @Valid @RequestBody ObjectionReviewRequest request
    ) {
        adminObjectionFacade.reject(admin.getMemberId(), objectionId, noteOf(request));
    }

    private String noteOf(ObjectionReviewRequest request) {
        return request == null ? null : request.note();
    }
}
