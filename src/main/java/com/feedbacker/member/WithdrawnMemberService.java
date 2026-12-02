package com.feedbacker.member;

import com.feedbacker.global.common.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * 탈퇴 후 30일 재가입 제한.
 * 탈퇴할 때 이메일·카카오 회원번호를 HMAC-SHA256 해시로 바꿔 저장하고, 가입할 때 같은 해시가 있으면 막는다.
 * 해시는 비밀키 없이는 원래 값으로 되돌리거나 추측해서 맞춰볼 수 없다
 */
@Service
public class WithdrawnMemberService {

	public static final int RESTRICTION_DAYS = 30;
	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final WithdrawnMemberRepository withdrawnMemberRepository;
	private final SecretKeySpec hashKey;

	public WithdrawnMemberService(
			WithdrawnMemberRepository withdrawnMemberRepository,
			@Value("${withdrawal.hash-secret}") String hashSecret) {
		this.withdrawnMemberRepository = withdrawnMemberRepository;
		this.hashKey = new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
	}

	/** 4-4 회원 탈퇴 시 기록 (이메일, 카카오 회원번호 중 있는 것만) */
	@Transactional
	public void record(String email, String kakaoId) {
		LocalDateTime now = LocalDateTime.now(SEOUL);
		for (String hash : hashes(email, kakaoId)) {
			withdrawnMemberRepository.save(WithdrawnMember.of(hash, now));
		}
	}

	/** 1-1 인증번호 발송, 1-3 회원가입, 3-1 카카오 첫 가입에서 호출 */
	@Transactional(readOnly = true)
	public void validateCanSignUp(String email, String kakaoId) {
		List<String> hashes = hashes(email, kakaoId);
		if (hashes.isEmpty()) {
			return;
		}
		LocalDateTime threshold = LocalDateTime.now(SEOUL).minusDays(RESTRICTION_DAYS);
		withdrawnMemberRepository
				.findTopByIdentifierHashInAndWithdrawnAtAfterOrderByWithdrawnAtDesc(hashes, threshold)
				.ifPresent(record -> {
					String availableDate = record.getWithdrawnAt().plusDays(RESTRICTION_DAYS).toLocalDate().toString();
					throw new CustomException(HttpStatus.CONFLICT,
							"탈퇴 후 " + RESTRICTION_DAYS + "일 동안은 다시 가입할 수 없습니다. ("
									+ availableDate + "부터 가입 가능)");
				});
	}

	/** 30일 지난 기록 삭제 (스케줄러 전용) */
	@Transactional
	public int purgeExpired() {
		LocalDateTime threshold = LocalDateTime.now(SEOUL).minusDays(RESTRICTION_DAYS);
		return withdrawnMemberRepository.deleteAllWithdrawnBefore(threshold);
	}

	private List<String> hashes(String email, String kakaoId) {
		List<String> hashes = new ArrayList<>();
		if (StringUtils.hasText(email)) {
			hashes.add(hash("EMAIL:" + EmailVerificationService.normalize(email)));
		}
		if (StringUtils.hasText(kakaoId)) {
			hashes.add(hash("KAKAO:" + kakaoId.trim()));
		}
		return hashes;
	}

	private String hash(String value) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(hashKey);
			return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("탈퇴 기록 해시 생성 실패", e);
		}
	}
}
