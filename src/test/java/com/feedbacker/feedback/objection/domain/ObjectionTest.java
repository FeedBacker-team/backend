package com.feedbacker.feedback.objection.domain;

import com.feedbacker.global.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("이의제기 도메인")
class ObjectionTest {

    private static final UUID FEEDBACK_ID = UUID.randomUUID();
    private static final UUID ADMIN_ID = UUID.randomUUID();

    @Test
    @DisplayName("신청하면 사유 앞뒤 공백을 지우고 검토 대기 상태가 된다")
    void submit() {
        Objection objection = Objection.submit(FEEDBACK_ID, ObjectionType.FAITHFUL_ANSWER, "  성실하게 작성했습니다.  ");

        assertThat(objection.getStatus()).isEqualTo(ObjectionStatus.PENDING);
        assertThat(objection.getReason()).isEqualTo("성실하게 작성했습니다.");
        assertThat(objection.getProcessedAt()).isNull();
    }

    @Test
    @DisplayName("유형이 없거나 사유가 공백이면 신청할 수 없다")
    void submitInvalid() {
        assertThatThrownBy(() -> Objection.submit(FEEDBACK_ID, null, "사유"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_TYPE_REQUIRED.getMessage());
        assertThatThrownBy(() -> Objection.submit(FEEDBACK_ID, ObjectionType.OTHER, "   "))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_REASON_REQUIRED.getMessage());
    }

    @Test
    @DisplayName("인용하면 처리한 어드민과 시각이 남고, 사유는 선택이다")
    void accept() {
        Objection objection = pending();

        objection.accept(ADMIN_ID, null);

        assertThat(objection.getStatus()).isEqualTo(ObjectionStatus.ACCEPTED);
        assertThat(objection.getProcessedBy()).isEqualTo(ADMIN_ID);
        assertThat(objection.getProcessedAt()).isNotNull();
        assertThat(objection.getResultNote()).isNull();
    }

    @Test
    @DisplayName("기각은 사유가 필수다")
    void rejectRequiresNote() {
        Objection objection = pending();

        assertThatThrownBy(() -> objection.reject(ADMIN_ID, " "))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_REJECT_NOTE_REQUIRED.getMessage());
        assertThat(objection.isPending()).isTrue();

        objection.reject(ADMIN_ID, "답변이 질문과 무관합니다.");
        assertThat(objection.getStatus()).isEqualTo(ObjectionStatus.REJECTED);
        assertThat(objection.getResultNote()).isEqualTo("답변이 질문과 무관합니다.");
    }

    @Test
    @DisplayName("이미 처리된 이의제기는 다시 처리할 수 없다")
    void cannotProcessTwice() {
        Objection objection = pending();
        objection.accept(ADMIN_ID, null);

        assertThatThrownBy(() -> objection.reject(ADMIN_ID, "사유"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_ALREADY_PROCESSED.getMessage());
        assertThatThrownBy(objection::cancelByTesterWithdrawal)
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("탈퇴 정산은 시스템 처리로 남는다 (처리자 없음)")
    void settleByWithdrawal() {
        Objection accepted = pending();
        accepted.acceptByWriterWithdrawal();
        Objection canceled = pending();
        canceled.cancelByTesterWithdrawal();

        assertThat(accepted.getStatus()).isEqualTo(ObjectionStatus.ACCEPTED);
        assertThat(accepted.getProcessedBy()).isNull();
        assertThat(accepted.getResultNote()).isEqualTo(Objection.ACCEPTED_BY_WRITER_WITHDRAWAL_NOTE);
        assertThat(canceled.getStatus()).isEqualTo(ObjectionStatus.CANCELED);
        assertThat(canceled.getResultNote()).isEqualTo(Objection.CANCELED_BY_TESTER_WITHDRAWAL_NOTE);
    }

    private Objection pending() {
        return Objection.submit(FEEDBACK_ID, ObjectionType.REJECT_REASON_MISMATCH, "거절 사유가 다릅니다.");
    }
}
