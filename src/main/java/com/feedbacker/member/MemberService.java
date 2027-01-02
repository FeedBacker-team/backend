package com.feedbacker.member;

import com.feedbacker.global.common.CustomException;
import com.feedbacker.global.storage.SupabaseStorageService;
import com.feedbacker.member.dto.*;
import com.feedbacker.project.domain.ProjectTag;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MemberService {

    private static final Pattern NICKNAME_PATTERN = Pattern.compile("^\\S{1,10}$");
    private static final Pattern LINK_URL_PATTERN = Pattern.compile("^https?://\\S+$");
    private static final int MAX_LINK_URL_LENGTH = 512;

    private final MemberRepository memberRepository;
    private final SupabaseStorageService storageService;

    /** 4-1 닉네임 중복 확인 (로그인 상태면 내 현재 닉네임은 사용 가능으로 처리) */
    @Transactional(readOnly = true)
    public NicknameCheckResponse checkNickname(String nickname, UUID loginMemberId) {
        if (nickname == null || !NICKNAME_PATTERN.matcher(nickname).matches()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "닉네임은 1자 이상 10자 이내로 입력해 주세요.");
        }
        if (isNicknameTaken(nickname, loginMemberId)) {
            throw nicknameConflict();
        }
        return new NicknameCheckResponse(true, "사용 가능한 닉네임입니다.");
    }

    /** 4-2 기본 프로필 설정 */
    @Transactional
    public ProfileUpdateResponse updateProfile(UUID memberId, ProfileUpdateRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));

        Role role = parseRole(request.role());
        List<MemberLink> links = parseLinks(request.links(), request.introLink());
        List<ProjectTag> interests = parseInterests(request.interests());

        if (isNicknameTaken(request.nickname(), memberId)) {
            throw nicknameConflict();
        }

        member.updateProfile(
                blankToNull(request.profileImagePath()),
                request.nickname(),
                role,
                blankToNull(request.bio()),
                links,
                interests);

        try {
            memberRepository.flush(); // 동시에 같은 닉네임으로 저장되는 경우 여기서 걸림
        } catch (DataIntegrityViolationException e) {
            throw nicknameConflict();
        }
        return ProfileUpdateResponse.from(member, toImageUrl(member.getProfileImage()));
    }

    private boolean isNicknameTaken(String nickname, UUID excludeMemberId) {
        return excludeMemberId == null
                ? memberRepository.existsByNickname(nickname)
                : memberRepository.existsByNicknameAndIdNot(nickname, excludeMemberId);
    }

    private Role parseRole(String value) {
        try {
            return Role.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "직군을 올바르게 선택해 주세요.");
        }
    }

    /**
     * 4-2 소개 링크 (최대 3개, 같은 종류 여러 개 가능).
     * links를 안 보냈으면 예전 방식의 intro_link를 링크 1개(ETC)로 저장한다 (프론트 전환 기간용).
     * links를 보내면 intro_link는 무시하고, 빈 배열이면 링크를 모두 지운다
     */
    private List<MemberLink> parseLinks(List<ProfileUpdateRequest.LinkRequest> values, String introLink) {
        if (values == null) {
            String legacyLink = blankToNull(introLink);
            return legacyLink == null ? List.of() : List.of(new MemberLink(MemberLink.Type.ETC, legacyLink));
        }
        if (values.size() > MemberLink.MAX_COUNT) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "링크는 최대 3개까지 등록할 수 있습니다.");
        }

        List<MemberLink> result = new ArrayList<>();
        for (ProfileUpdateRequest.LinkRequest value : values) {
            MemberLink.Type type = parseLinkType(value == null ? null : value.type());
            String url = value.url() == null ? null : value.url().trim();
            if (url == null || !LINK_URL_PATTERN.matcher(url).matches()) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "링크는 http:// 또는 https://로 시작하는 URL이어야 합니다.");
            }
            if (url.length() > MAX_LINK_URL_LENGTH) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "링크는 512자 이내로 입력해 주세요.");
            }
            result.add(new MemberLink(type, url));
        }
        return result;
    }

    private MemberLink.Type parseLinkType(String value) {
        try {
            return MemberLink.Type.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "링크 종류를 올바르게 선택해 주세요.");
        }
    }

    /** 안 보내거나 빈 배열이면 빈 목록, 보내면 중복 불가 (개수 제한 없음) */
    private List<ProjectTag> parseInterests(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        List<ProjectTag> result = new ArrayList<>();
        for (String value : values) {
            try {
                result.add(ProjectTag.valueOf(value.trim().toUpperCase()));
            } catch (IllegalArgumentException | NullPointerException e) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "관심 분야를 올바르게 선택해 주세요.");
            }
        }
        if (new HashSet<>(result).size() != result.size()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "중복된 관심 분야를 선택할 수 없습니다.");
        }
        return result;
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static CustomException nicknameConflict() {
        return new CustomException(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다.");
    }

    public Member getMember(UUID memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));
    }

    // 관심 분야(지연 로딩) 등을 읽으므로 트랜잭션 안에서 조회
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID memberId) {
        Member member = getMember(memberId);
        return ProfileResponse.from(member, toImageUrl(member.getProfileImage()));
    }

    /** 4-3 다른 사용자 프로필 조회 (없는 회원, 탈퇴한 회원, 프로필 미완성 회원은 404) */
    @Transactional(readOnly = true)
    public PublicProfileResponse getPublicProfile(UUID userId) {
        Member member = memberRepository.findById(userId)
                .filter(Member::isProfileCompleted)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));
        return PublicProfileResponse.from(member, toImageUrl(member.getProfileImage()));
    }

    @Transactional
    public void updateInterests(
            UUID memberId,
            InterestsUpdateRequest request
    ){
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "회원 정보를 찾을 수 없습니다."
                ));

        if (request.interests() == null) {
            throw new CustomException(
                    HttpStatus.BAD_REQUEST,
                    "관심 분야 목록은 필수입니다."
            );
        }

        List<ProjectTag> interests = parseInterests(request.interests());
        member.updateInterests(interests);

    }

    /** DB에 저장된 이미지 path → 프론트에 줄 URL (미등록이면 null → 프론트에서 기본 아바타) */
    public String toImageUrl(String path) {
        return StringUtils.hasText(path) ? storageService.createPublicUrl(path) : null;
    }
}
