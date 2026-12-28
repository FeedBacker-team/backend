package com.feedbacker.feedback.objection.domain;

import com.feedbacker.global.common.BaseTimeEntity;
import com.feedbacker.global.exception.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 거절된 피드백에 대한 테스터의 이의제기와 그 처리 기록 (피드백당 1건).
 * 피드백의 진행 상태(OBJECTED 등)는 feedback 모듈이, 신청 내용과 검토 기록은 이 도메인이 관리한다.
 * 두 상태는 항상 같은 트랜잭션에서, 피드백 락을 잡은 채로 함께 바뀐다
 */
@Entity
@Table(
        name = "objections",
        uniqueConstraints = @UniqueConstraint(name = "uk_objection_feedback", columnNames = "feedback_id"),
        indexes = @Index(name = "idx_objection_status_created", columnList = "status, created_at")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Objection extends BaseTimeEntity {

    static final String ACCEPTED_BY_WRITER_WITHDRAWAL_NOTE = "모집글 작성자 탈퇴로 이의제기가 자동 인용되었습니다.";
    static final String CANCELED_BY_TESTER_WITHDRAWAL_NOTE = "테스터 탈퇴로 이의제기가 취소되었습니다.";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "objection_id")
    private UUID id;

    /** 이의제기 대상 피드백 (피드백 삭제 시 CASCADE) */
    @Column(name = "feedback_id", nullable = false, updatable = false)
    private UUID feedbackId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50, updatable = false)
    private ObjectionType type;

    /** 이의제기 신청 사유 */
    @Column(nullable = false, columnDefinition = "TEXT", updatable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ObjectionStatus status;

    /** 처리 결과 사유 */
    @Column(columnDefinition = "TEXT")
    private String resultNote;

    /** 처리한 어드민 id. 시스템이 처리했으면 null */
    @Column
    private UUID processedBy;

    @Column
    private LocalDateTime processedAt;

    private Objection(UUID feedbackId, ObjectionType type, String reason) {
        this.feedbackId = feedbackId;
        this.type = type;
        this.reason = reason;
        this.status = ObjectionStatus.PENDING;
    }

    /** 새 이의제기 신청 */
    public static Objection submit(UUID feedbackId, ObjectionType type, String reason) {
        if (type == null) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_TYPE_REQUIRED);
        }
        if (isBlank(reason)) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_REASON_REQUIRED);
        }
        return new Objection(feedbackId, type, reason.strip());
    }

    /** 어드민 인용. 사유는 선택 */
    public void accept(UUID adminId, String note) {
        validatePending();
        finish(ObjectionStatus.ACCEPTED, adminId, isBlank(note) ? null : note.strip());
    }

    /** 어드민 기각. 테스터에게 보여줄 사유가 필수 */
    public void reject(UUID adminId, String note) {
        validatePending();
        if (isBlank(note)) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_REJECT_NOTE_REQUIRED);
        }
        finish(ObjectionStatus.REJECTED, adminId, note.strip());
    }

    /** 모집글 작성자 탈퇴로 자동 인용 */
    public void acceptByWriterWithdrawal() {
        validatePending();
        finish(ObjectionStatus.ACCEPTED, null, ACCEPTED_BY_WRITER_WITHDRAWAL_NOTE);
    }

    /** 테스터 탈퇴로 취소 */
    public void cancelByTesterWithdrawal() {
        validatePending();
        finish(ObjectionStatus.CANCELED, null, CANCELED_BY_TESTER_WITHDRAWAL_NOTE);
    }

    public boolean isPending() {
        return this.status == ObjectionStatus.PENDING;
    }

    /** 검토 대기 상태가 아니면 예외 */
    private void validatePending() {
        if (!isPending()) {
            throw new BusinessException(ObjectionErrorCode.OBJECTION_ALREADY_PROCESSED);
        }
    }

    private void finish(ObjectionStatus status, UUID processedBy, String resultNote) {
        this.status = status;
        this.processedBy = processedBy;
        this.processedAt = LocalDateTime.now();
        this.resultNote = resultNote;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
