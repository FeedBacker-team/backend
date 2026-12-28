package com.feedbacker.feedback.objection.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.app.dto.PageResult;

import java.util.List;

/** ReportListResponse와 같은 페이지 응답 형식 */
public record AdminObjectionListResponse(
        @JsonProperty("total_count")
        long totalCount,

        int page,

        int size,

        @JsonProperty("has_next")
        boolean hasNext,

        List<AdminObjectionSummaryResponse> objections
) {
    public static AdminObjectionListResponse from(PageResult<Objection> result) {
        return new AdminObjectionListResponse(
                result.totalCount(),
                result.page(),
                result.size(),
                result.hasNext(),
                result.content().stream().map(AdminObjectionSummaryResponse::from).toList()
        );
    }
}
