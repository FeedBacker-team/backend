package com.feedbacker.stats.controller;

import com.feedbacker.stats.domain.dto.response.DailyUserStatsResponse;
import com.feedbacker.stats.domain.dto.response.StatsSummaryResponse;
import com.feedbacker.stats.service.AdminStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final AdminStatsService adminStatsService;

    /** 오늘 요약 (전체 회원, 가입, 탈퇴, DAU, MAU) */
    @GetMapping("/summary")
    public StatsSummaryResponse getSummary() {
        return adminStatsService.getSummary();
    }

    /** 일별 가입·탈퇴·DAU·MAU (기간 미지정 시 최근 30일, 최대 1년) */
    @GetMapping("/users/daily")
    public DailyUserStatsResponse getDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return adminStatsService.getDaily(from, to);
    }
}
