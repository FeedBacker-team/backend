package com.feedbacker.feedback.objection.app;

import com.feedbacker.feedback.domain.Feedback;
import com.feedbacker.feedback.domain.dto.request.FeedbackRejectRequest;
import com.feedbacker.feedback.domain.type.FeedbackStatus;
import com.feedbacker.feedback.domain.type.RejectType;
import com.feedbacker.feedback.exception.FeedbackErrorCode;
import com.feedbacker.feedback.repository.FeedbackRepository;
import com.feedbacker.feedback.service.FeedbackRewardService;
import com.feedbacker.feedback.support.FeedbackReader;
import com.feedbacker.feedbackpost.domain.FeedbackPost;
import com.feedbacker.feedbackpost.domain.type.TargetType;
import com.feedbacker.feedbackpost.repository.FeedbackPostRepository;
import com.feedbacker.feedbackpost.service.FeedbackPostService;
import com.feedbacker.global.exception.BusinessException;
import com.feedbacker.member.Member;
import com.feedbacker.member.MemberRepository;
import com.feedbacker.feedback.objection.app.dto.ObjectionDetail;
import com.feedbacker.feedback.objection.app.dto.PageResult;
import com.feedbacker.feedback.objection.app.facade.AdminObjectionFacade;
import com.feedbacker.feedback.objection.app.facade.ObjectionFacade;
import com.feedbacker.feedback.objection.app.usecase.AcceptObjectionByWriterWithdrawalUseCase;
import com.feedbacker.feedback.objection.app.usecase.CancelObjectionByTesterWithdrawalUseCase;
import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionErrorCode;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import com.feedbacker.feedback.objection.domain.ObjectionType;
import com.feedbacker.project.domain.Project;
import com.feedbacker.project.repository.ProjectRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.feedbacker.project.domain.ProjectTag.WEB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** 이의제기(facade + usecase + 리포지토리)와 피드백 상태 변경을 실제 DB로 함께 검증한다 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:objection;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({FeedbackReader.class, ObjectionFacadeIntegrationTest.ObjectionModule.class})
@DisplayName("이의제기 신청·검토·탈퇴 정산")
class ObjectionFacadeIntegrationTest {

    private static final int REWARD = 10;

    @TestConfiguration
    @ComponentScan(basePackages = "com.feedbacker.feedback.objection")
    static class ObjectionModule {
    }

    @MockitoBean FeedbackPostService feedbackPostService;
    @MockitoBean FeedbackRewardService feedbackRewardService;

    @Autowired ObjectionFacade objectionFacade;
    @Autowired AdminObjectionFacade adminObjectionFacade;
    @Autowired AcceptObjectionByWriterWithdrawalUseCase acceptObjectionByWriterWithdrawalUseCase;
    @Autowired CancelObjectionByTesterWithdrawalUseCase cancelObjectionByTesterWithdrawalUseCase;

    @Autowired FeedbackRepository feedbackRepository;
    @Autowired FeedbackPostRepository feedbackPostRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired EntityManager entityManager;

    private FeedbackPost post;
    private Member tester;
    private UUID feedbackId;
    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        Member writer = memberRepository.save(Member.createEmailMember("writer@example.com", "test-password"));
        Project project = projectRepository.save(Project.create(
                writer, "프로젝트", "설명", List.of(WEB),
                "https://example.com", "https://example.com/thumbnail.png"));
        post = savePost(writer, project);
        tester = memberRepository.save(Member.createEmailMember("tester@example.com", "test-password"));
        feedbackId = saveRejectedFeedback(post, tester);
        given(feedbackPostService.getFeedbackPostIncludingDeletedForUpdate(post.getId()))
                .willAnswer(invocation -> feedbackPostRepository.findById(post.getId()).orElseThrow());
        flushAndClear();
    }

    @Test
    @DisplayName("신청하면 피드백은 이의제기 상태가 되고 검토 대기 이의제기가 생긴다")
    void submit() {
        UUID objectionId = submit(tester.getId());
        flushAndClear();

        assertThat(feedback().getStatus()).isEqualTo(FeedbackStatus.OBJECTED);
        Objection objection = objectionFacade.getMine(tester.getId(), feedbackId);
        assertThat(objection.getId()).isEqualTo(objectionId);
        assertThat(objection.getStatus()).isEqualTo(ObjectionStatus.PENDING);
        assertThat(objection.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("본인 피드백이 아니거나 이미 신청했으면 신청할 수 없다")
    void submitRejected() {
        UUID otherId = memberRepository.save(Member.createEmailMember("other@example.com", "pw")).getId();
        assertThatThrownBy(() -> submit(otherId))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_ACCESS_DENIED.getMessage());

        submit(tester.getId());
        flushAndClear();
        assertThatThrownBy(() -> submit(tester.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(FeedbackErrorCode.FEEDBACK_NOT_REJECTED.getMessage());
    }

    @Test
    @DisplayName("인용하면 피드백이 인용 상태가 되고 플랫폼이 보상을 지급한다")
    void accept() {
        UUID objectionId = submit(tester.getId());
        flushAndClear();

        adminObjectionFacade.accept(adminId, objectionId, "성실한 답변으로 확인됨");
        flushAndClear();

        Feedback feedback = feedback();
        assertThat(feedback.getStatus()).isEqualTo(FeedbackStatus.OBJECTION_ACCEPTED);
        assertThat(feedback.getRewardAcorn()).isEqualTo(REWARD);
        verify(feedbackRewardService).payReward(any(Feedback.class), any(FeedbackPost.class));

        ObjectionDetail result = adminObjectionFacade.getObjectionDetail(objectionId);
        assertThat(result.status()).isEqualTo(ObjectionStatus.ACCEPTED);
        assertThat(result.processedBy()).isEqualTo(adminId);
        assertThat(result.testerNickname()).isEqualTo(tester.getNickname());
        assertThat(result.rejectType()).isEqualTo(RejectType.LOW_EFFORT_ANSWER.name());
    }

    @Test
    @DisplayName("기각하면 피드백이 기각 상태가 되고 보상은 없다. 처리된 건은 다시 처리할 수 없다")
    void reject() {
        UUID objectionId = submit(tester.getId());
        flushAndClear();

        adminObjectionFacade.reject(adminId, objectionId, "답변이 질문과 무관합니다.");
        flushAndClear();

        assertThat(feedback().getStatus()).isEqualTo(FeedbackStatus.OBJECTION_REJECTED);
        assertThat(objectionFacade.getMine(tester.getId(), feedbackId).getResultNote())
                .isEqualTo("답변이 질문과 무관합니다.");
        verify(feedbackRewardService, never()).payReward(any(), any());

        assertThatThrownBy(() -> adminObjectionFacade.accept(adminId, objectionId, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_ALREADY_PROCESSED.getMessage());
    }

    @Test
    @DisplayName("어드민 목록은 상태로 거를 수 있다")
    void list() {
        UUID objectionId = submit(tester.getId());
        flushAndClear();

        PageResult<Objection> pending = adminObjectionFacade.getObjections(ObjectionStatus.PENDING, 0, 20);
        PageResult<Objection> accepted = adminObjectionFacade.getObjections(ObjectionStatus.ACCEPTED, 0, 20);

        assertThat(pending.totalCount()).isEqualTo(1);
        assertThat(pending.content().getFirst().getId()).isEqualTo(objectionId);
        assertThat(accepted.content()).isEmpty();
    }

    @Test
    @DisplayName("회원 탈퇴 정산은 이의제기 기록을 시스템 처리로 맞춘다")
    void settleByWithdrawal() {
        UUID objectionId = submit(tester.getId());
        flushAndClear();

        cancelObjectionByTesterWithdrawalUseCase.execute(feedbackId);
        flushAndClear();
        ObjectionDetail canceled = adminObjectionFacade.getObjectionDetail(objectionId);
        assertThat(canceled.status()).isEqualTo(ObjectionStatus.CANCELED);
        assertThat(canceled.processedBy()).isNull();

        // 이미 처리된 건이나 기록이 없는 피드백은 탈퇴를 막지 않고 넘어간다
        acceptObjectionByWriterWithdrawalUseCase.execute(feedbackId);
        acceptObjectionByWriterWithdrawalUseCase.execute(UUID.randomUUID());
        flushAndClear();
        assertThat(adminObjectionFacade.getObjectionDetail(objectionId).status())
                .isEqualTo(ObjectionStatus.CANCELED);
    }

    @Test
    @DisplayName("다른 회원은 이의제기를 조회할 수 없다")
    void getMineDenied() {
        submit(tester.getId());
        flushAndClear();

        assertThatThrownBy(() -> objectionFacade.getMine(UUID.randomUUID(), feedbackId))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ObjectionErrorCode.OBJECTION_ACCESS_DENIED.getMessage());
    }

    private UUID submit(UUID memberId) {
        return objectionFacade.submit(
                memberId, feedbackId, ObjectionType.FAITHFUL_ANSWER, "요청사항대로 성실하게 작성했습니다.");
    }

    private Feedback feedback() {
        return feedbackRepository.findById(feedbackId).orElseThrow();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private FeedbackPost savePost(Member writer, Project project) {
        LocalDateTime now = LocalDateTime.now();
        return feedbackPostRepository.save(FeedbackPost.builder()
                .writerId(writer.getId())
                .writerName("작성자")
                .title("이의제기 모집글")
                .targetType(TargetType.SERVICE_LINK)
                .serviceUrl("https://example.com")
                .slotCapacity(5)
                .depositAcorn(REWARD * 5)
                .rewardAcorn(REWARD)
                .startAt(now.minusDays(1))
                .endAt(now.plusDays(7))
                .project(project)
                .build());
    }

    private UUID saveRejectedFeedback(FeedbackPost post, Member tester) {
        Feedback feedback = Feedback.create(post, tester);
        feedback.submit(List.of());
        feedback.reject(new FeedbackRejectRequest(RejectType.LOW_EFFORT_ANSWER, "거절 사유".repeat(30)));
        return feedbackRepository.save(feedback).getId();
    }
}
