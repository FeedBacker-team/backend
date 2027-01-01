package com.feedbacker.member;

import com.feedbacker.acorn.domain.AcornHistory;
import com.feedbacker.global.common.BaseTimeEntity;
import com.feedbacker.member.humidity.HumidityPolicy;
import com.feedbacker.member.humidity.TreeGrade;
import com.feedbacker.project.domain.ProjectTag;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_member_provider_provider_id", columnNames = {"provider", "provider_id"}))
public class Member extends BaseTimeEntity {

    public static final BigDecimal DEFAULT_HUMIDITY = new BigDecimal("30.00");

    // 영구 정지는 정지 종료 시각을 이 값으로 고정
    public static final LocalDateTime PERMANENT_BAN_UNTIL = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    public static final int CURRENT_INTEREST_SCHEMA_VERSION = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    // 카카오 가입자는 이메일 동의를 안 하면 null
    @Column(unique = true)
    private String email;

    // 카카오 가입자는 null
    private String password;

    @Column(unique = true, length = 10)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Role role;

    // 관리자 지정은 DB에서 직접 변경
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Authority authority = Authority.USER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuthProvider provider;

    // 카카오 회원번호 (이메일 가입자는 null)
    @Column(name = "provider_id")
    private String providerId;

    @Column(length = 512)
    private String profileImage;

    @Column(length = 512)
    private String portfolioLink;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal humidity = DEFAULT_HUMIDITY;

    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt = Instant.now();

    @Column(name = "last_decay_at")
    private Instant lastDecayAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TreeGrade grade = TreeGrade.NORMAL;

    @OneToOne(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private AcornWallet acornWallet;

    @OneToMany(mappedBy = "member", cascade = CascadeType.REMOVE)
    private List<AcornHistory> acornHistories = new ArrayList<>();

    // 관심 분야
    @ElementCollection
    @CollectionTable(name = "member_interest", joinColumns = @JoinColumn(name = "member_id"))
    @OrderColumn(name = "interest_order")
    @Enumerated(EnumType.STRING)
    @Column(name = "interest", nullable = false, length = 20)
    private List<ProjectTag> interests = new ArrayList<>();

    @Column(name = "interest_schema_version", nullable = false)
    private int interestSchemaVersion = CURRENT_INTEREST_SCHEMA_VERSION;

    private LocalDateTime deactivatedAt;

    // 이 시각 전까지 이용 정지 (null이면 정지 이력 없음)
    private LocalDateTime bannedUntil;

    private Member(String email, String password, AuthProvider provider, String providerId) {
        this.email = email;
        this.password = password;
        this.provider = provider;
        this.providerId = providerId;
        this.authority = Authority.USER;
        this.humidity = DEFAULT_HUMIDITY;
        this.grade = TreeGrade.fromHumidity(DEFAULT_HUMIDITY);
    }

    /** 이메일 회원가입 (password는 암호화된 값) */
    public static Member createEmailMember(String email, String encodedPassword) {
        return new Member(email, encodedPassword, AuthProvider.EMAIL, null);
    }

    /** 카카오 회원가입 (email은 null 가능) */
    public static Member createKakaoMember(String kakaoId, String email) {
        return new Member(email, null, AuthProvider.KAKAO, kakaoId);
    }

    /** 4-2 기본 프로필 설정 */
    public void updateProfile(String profileImage, String nickname, Role role,
                              String portfolioLink, List<ProjectTag> interests) {
        this.profileImage = profileImage;
        this.nickname = nickname;
        this.role = role;
        this.portfolioLink = portfolioLink;
        this.interests.clear();
        if (interests != null) {
            this.interests.addAll(interests);
        }

        this.interestSchemaVersion = CURRENT_INTEREST_SCHEMA_VERSION;
    }

    /** 2-5 비밀번호 재설정 (encodedPassword는 암호화된 값) */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    /** 습도 변경 시 나무 등급도 같이 갱신 */
    public void changeHumidity(BigDecimal humidity) {
        this.humidity = humidity
                .max(BigDecimal.ZERO)
                .min(HumidityPolicy.MAX);
        this.grade = TreeGrade.fromHumidity(this.humidity);
    }
    /**활동 시간 기록 메서드 추가 */
    public void recordQaActivity(Instant now) {
        this.lastActivityAt = now;
        this.lastDecayAt = null;
    }

    /**
     * 미활동 감점 메서드 추가
     */
    public void applyInactivityDecay(Instant now) {
        if (humidity.compareTo(HumidityPolicy.DECAY_FLOOR) <= 0) {
            return;
        }
        if (now.isBefore(lastActivityAt.plus(HumidityPolicy.INACTIVE_PERIOD))) {
            return;
        }
        if (lastDecayAt != null && now.isBefore(lastDecayAt.plus(HumidityPolicy.DECAY_INTERVAL))) {
            return;
        }
        changeHumidity(humidity.subtract(HumidityPolicy.DECAY).max(HumidityPolicy.DECAY_FLOOR));

        lastDecayAt = now;
    }


    /** 습도 감소 (0 미만으로는 내려가지 않음). 실제로 감소한 양을 반환 */
    public BigDecimal decreaseHumidity(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("감소할 습도는 양수여야 합니다.");
        }
        BigDecimal before = this.humidity;
        changeHumidity(before.subtract(amount).max(BigDecimal.ZERO));
        return before.subtract(this.humidity);
    }

    /** 습도 증가 (제재 원복용) */
    public void increaseHumidity(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("증가할 습도는 양수여야 합니다.");
        }
        changeHumidity(this.humidity.add(amount));
    }

    /**
     * days일 동안 이용 정지 (이미 정지 중이면 남은 기간에 이어서 연장).
     * 영구 정지 중이면 연장하지 않고 false 반환
     */
    public boolean ban(int days, LocalDateTime now) {
        if (days <= 0) {
            throw new IllegalArgumentException("정지 일수는 양수여야 합니다.");
        }
        if (isPermanentlyBanned()) {
            return false;
        }
        LocalDateTime base = isBanned(now) ? this.bannedUntil : now;
        this.bannedUntil = base.plusDays(days);
        return true;
    }

    /** 영구 정지. 이미 영구 정지 중이면 false 반환 */
    public boolean banPermanently() {
        if (isPermanentlyBanned()) {
            return false;
        }
        this.bannedUntil = PERMANENT_BAN_UNTIL;
        return true;
    }

    public boolean needsInterestReselection() {
        return interestSchemaVersion < CURRENT_INTEREST_SCHEMA_VERSION;
    }


    public void updateInterests(List<ProjectTag> interests) {
        if (interests == null) {
            throw new IllegalArgumentException("관심 분야 목록은 필수입니다.");
        }

        if (interests.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("관심 분야는 null일 수 없습니다.");
        }

        if (new java.util.HashSet<>(interests).size() != interests.size()) {
            throw new IllegalArgumentException("중복된 관심 분야를 선택할 수 없습니다.");
        }

        List<ProjectTag> selectedInterests = new ArrayList<>(interests);

        this.interests.clear();
        this.interests.addAll(selectedInterests);
        this.interestSchemaVersion = CURRENT_INTEREST_SCHEMA_VERSION;
    }

    /** 정지 종료 시각을 다시 계산한 값으로 바꿈 (제재 원복용, null이면 정지 해제) */
    public void changeBannedUntil(LocalDateTime bannedUntil) {
        this.bannedUntil = bannedUntil;
    }

    public boolean isBanned(LocalDateTime now) {
        return bannedUntil != null && bannedUntil.isAfter(now);
    }

    public boolean isPermanentlyBanned() {
        return isPermanentBanUntil(bannedUntil);
    }

    /** 정지 종료 시각이 영구 정지를 뜻하는지 */
    public static boolean isPermanentBanUntil(LocalDateTime bannedUntil) {
        return PERMANENT_BAN_UNTIL.equals(bannedUntil);
    }

    /** 필수 프로필(닉네임, 직군)을 입력했는지 */
    public boolean isProfileCompleted() {
        return nickname != null && role != null;
    }

    public List<ProjectTag> getInterests() {
        return List.copyOf(interests);
    }

}