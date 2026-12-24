package com.feedbacker.global.common;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ClientPlatformTest {

    @ParameterizedTest(name = "[{0}] → {1}")
    @CsvSource({",WEB", "'',WEB", "WEB,WEB", "IOS,IOS", "' android ',ANDROID", "windows,WEB"})
    void fromHeader(String header, ClientPlatform expected) {
        assertThat(ClientPlatform.fromHeader(header)).isEqualTo(expected);
    }
}
