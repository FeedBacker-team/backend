package com.feedbacker.member.humidity;

import com.feedbacker.feedback.domain.type.FeedbackStatus;
import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static com.feedbacker.member.humidity.HumidityPolicy.*;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class HumidityService {
    private final MemberRepository members;

    public Member getForUpdate(UUID id) {
        return members.findByIdForUpdate(id)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));
    }

    public void recordReview(UUID writerId) {
        getForUpdate(writerId).recordQaActivity(Instant.now());
    }

    // 피드백 채택 보상
    public void rewardFeedback(
            Member tester,
            FeedbackStatus status,
            boolean deletedPost
    ) {
        if (status == FeedbackStatus.OBJECTION_ACCEPTED
                || (status == FeedbackStatus.ACCEPTED
                && !deletedPost)) {

            tester.increaseHumidity(FEEDBACK_REWARD);
        }
    }

    // 노쇼 감점
    public void penalizeNoShow(UUID testerId) {
        if (testerId != null) {
            getForUpdate(testerId).decreaseHumidity(NO_SHOW);
        }
    }

    // QA 정상 완료 보상
    public void rewardCompletedQa(
            UUID writerId,
            int acceptedCount
    ) {
        if (acceptedCount > 0) {
            getForUpdate(writerId)
                    .increaseHumidity(QA_REWARD);
        }
    }

    // 미활동 회원 감점
    @Transactional
    public int decayBatch(Instant now) {

        var targets = members.findDecayTargets(
                now.minus(INACTIVE_PERIOD),
                now.minus(DECAY_INTERVAL),
                DECAY_FLOOR,
                PageRequest.of(0, 100)
        );

        for (Member member : targets) {
            member.applyInactivityDecay(now);
        }

        return targets.size();
    }

}
