package com.feedbacker.feedback.objection.app.dto;

import java.util.List;

public record PageResult<T>(
        List<T> content,
        long totalCount,
        int page,
        int size,
        boolean hasNext
) {
}
