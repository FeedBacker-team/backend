package com.feedbacker.feedback.objection.app.usecase;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.app.dto.PageResult;
import com.feedbacker.feedback.objection.app.support.ObjectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** 어드민 이의제기 목록 (status가 null이면 전체, 최신 신청순). 피드백 정보는 상세에서만 보여준다 */
@Component
@RequiredArgsConstructor
public class GetObjectionsUseCase {

    private final ObjectionReader objectionReader;

    public PageResult<Objection> getObjections(ObjectionStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Objection> objectionPage = objectionReader.getObjections(status, pageable);

        return new PageResult<>(
                objectionPage.getContent(),
                objectionPage.getTotalElements(),
                objectionPage.getNumber(),
                objectionPage.getSize(),
                objectionPage.hasNext()
        );
    }
}
