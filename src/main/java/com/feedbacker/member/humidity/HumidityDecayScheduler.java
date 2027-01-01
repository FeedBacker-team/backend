package com.feedbacker.member.humidity;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class HumidityDecayScheduler {

    private final HumidityService humidityService;

    @Scheduled(cron = "0 40 4 * * *", zone = "Asia/Seoul")
    public void decayInactiveMembers() {
        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MINUTES);

        while (humidityService.decayBatch(now) > 0) {
            //100명 단위로 감점 처리
        }
    }
}
