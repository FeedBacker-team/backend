package com.feedbacker.member;

import com.feedbacker.global.common.CustomException;
import com.feedbacker.global.storage.SupabaseStorageService;
import com.feedbacker.member.dto.InterestsUpdateRequest;
import com.feedbacker.member.dto.ProfileResponse;
import com.feedbacker.member.dto.ProfileUpdateRequest;
import com.feedbacker.project.domain.ProjectTag;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:member-interest-reselection;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(MemberService.class)
class MemberInterestReselectionTest {
    @Autowired MemberRepository members;
    @Autowired MemberService service;
    @Autowired EntityManager em;
    @MockitoBean SupabaseStorageService storage;

    private UUID memberId;

    @BeforeEach
    void createLegacyMember() {
        Member member = members.save(Member.createEmailMember("interest@example.com", "password"));
        member.updateProfile(null, "기존회원", Role.DEVELOPER, null, null, List.of(ProjectTag.COMMERCE));
        em.persist(AcornWallet.create(member, 100));
        em.flush();
        memberId = member.getId();
        // V23 적용 직후의 기존 회원 상태를 재현한다. 마이그레이션 자체의 테스트는 아니다.
        em.createNativeQuery("UPDATE member SET interest_schema_version = 1 WHERE id = :id")
                .setParameter("id", memberId).executeUpdate();
        em.clear();
        assertThat(service.getProfile(memberId).needsInterestReselection()).isTrue();
    }

    static Stream<List<String>> selections() {
        return Stream.of(List.of("FINTECH", "SPORTS"), List.of("COMMERCE"), List.of());
    }

    @ParameterizedTest
    @MethodSource("selections")
    void profileSaveCompletesReselectionAndPersistsInterests(List<String> interests) {
        service.updateProfile(memberId, profileRequest(interests));
        assertPersistedSelection(interests);
    }

    @ParameterizedTest
    @MethodSource("selections")
    void dedicatedSaveCompletesReselectionAndPreservesOtherProfileFields(List<String> interests) {
        service.updateInterests(memberId, new InterestsUpdateRequest(interests));
        assertPersistedSelection(interests);
        assertThat(service.getProfile(memberId).nickname()).isEqualTo("기존회원");
        assertThat(service.getProfile(memberId).role()).isEqualTo(Role.DEVELOPER);
    }

    @Test
    void omittedProfileInterestsCurrentlyClearSelectionAndCompleteReselection() {
        // 현재 프로필 API는 생략/null을 빈 목록으로 취급한다는 계약을 명시적으로 검증한다.
        service.updateProfile(memberId, profileRequest(null));
        assertPersistedSelection(List.of());
    }

    @Test
    void invalidProfileInterestsDoNotCompleteReselection() {
        assertThatThrownBy(() -> service.updateProfile(memberId, profileRequest(List.of("INVALID_TAG"))))
                .isInstanceOf(CustomException.class)
                .hasMessage("관심 분야를 올바르게 선택해 주세요.");
        em.clear();
        assertThat(service.getProfile(memberId).needsInterestReselection()).isTrue();
        assertThat(service.getProfile(memberId).interests()).containsExactly(ProjectTag.COMMERCE);
    }

    @Test
    void duplicateProfileInterestsDoNotCompleteReselection() {
        assertThatThrownBy(() -> service.updateProfile(memberId, profileRequest(List.of("SPORTS", "SPORTS"))))
                .isInstanceOf(CustomException.class)
                .hasMessage("중복된 관심 분야를 선택할 수 없습니다.");
        em.clear();
        assertThat(service.getProfile(memberId).needsInterestReselection()).isTrue();
    }

    @Test
    void newMemberDoesNotNeedReselection() {
        Member member = members.save(Member.createEmailMember("new@example.com", "password"));
        em.persist(AcornWallet.create(member, 100));
        em.flush();
        UUID id = member.getId();
        em.clear();
        assertThat(service.getProfile(id).needsInterestReselection()).isFalse();
    }

    private ProfileUpdateRequest profileRequest(List<String> interests) {
        return new ProfileUpdateRequest(null, "수정회원", "DEVELOPER", null, null, null, interests);
    }

    private void assertPersistedSelection(List<String> expected) {
        em.flush();
        em.clear();
        ProfileResponse response = service.getProfile(memberId);
        assertThat(response.interests()).containsExactlyElementsOf(
                expected.stream().map(ProjectTag::valueOf).toList());
        assertThat(response.needsInterestReselection()).isFalse();
        assertThat(members.findById(memberId).orElseThrow().getInterestSchemaVersion()).isEqualTo(2);
    }
}
