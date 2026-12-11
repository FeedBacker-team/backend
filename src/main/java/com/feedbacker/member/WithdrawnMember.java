package com.feedbacker.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 탈퇴 기록 (30일 재가입 제한용).
 * 원본 이메일·카카오 회원번호 대신 복원할 수 없는 해시값만 저장한다
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "withdrawn_member")
public class WithdrawnMember {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "withdrawn_member_id")
	private Long id;

	@Column(name = "identifier_hash", nullable = false, length = 64)
	private String identifierHash;

	@Column(name = "withdrawn_at", nullable = false)
	private LocalDateTime withdrawnAt;

	private WithdrawnMember(String identifierHash, LocalDateTime withdrawnAt) {
		this.identifierHash = identifierHash;
		this.withdrawnAt = withdrawnAt;
	}

	public static WithdrawnMember of(String identifierHash, LocalDateTime withdrawnAt) {
		return new WithdrawnMember(identifierHash, withdrawnAt);
	}
}
