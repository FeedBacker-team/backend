package com.feedbacker.member;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface WithdrawnMemberRepository extends JpaRepository<WithdrawnMember, Long> {

	/** 해시값 중 하나라도 기준 시각 이후에 탈퇴한 기록이 있으면 가장 최근 기록 */
	Optional<WithdrawnMember> findTopByIdentifierHashInAndWithdrawnAtAfterOrderByWithdrawnAtDesc(
			Collection<String> identifierHashes, LocalDateTime after);

	/** 기준 시각 이전 기록 일괄 삭제 (30일 지난 기록 정리용) */
	@Modifying
	@Query("DELETE FROM WithdrawnMember w WHERE w.withdrawnAt < :before")
	int deleteAllWithdrawnBefore(@Param("before") LocalDateTime before);
}
