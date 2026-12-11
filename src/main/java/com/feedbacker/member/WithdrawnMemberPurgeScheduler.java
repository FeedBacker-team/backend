package com.feedbacker.member;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WithdrawnMemberPurgeScheduler {

	private final WithdrawnMemberService withdrawnMemberService;

	// 매일 04:50, 탈퇴한 지 30일이 지난 재가입 제한 기록 삭제
	@Scheduled(cron = "0 50 4 * * *", zone = "Asia/Seoul")
	public void purgeExpired() {
		try {
			int deleted = withdrawnMemberService.purgeExpired();
			if (deleted > 0) {
				log.info("탈퇴 기록 삭제: {}건", deleted);
			}
		} catch (Exception e) {
			log.error("탈퇴 기록 삭제 실패 (다음 날 재시도)", e);
		}
	}
}
