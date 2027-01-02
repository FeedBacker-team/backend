package com.feedbacker.member;

import com.feedbacker.global.common.CustomException;
import com.feedbacker.member.dto.NaverTokenResponse;
import com.feedbacker.member.dto.NaverUserInfoResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

/**
 * 네이버 서버와 통신 (인가 코드 → 토큰 → 사용자 정보).
 * 네이버는 토큰을 요청할 때 redirect_uri 대신 state를 받는다 (콜백 주소는 개발자센터에 등록된 값으로 확인)
 */
@Slf4j
@Component
public class NaverClient {

    private static final String TOKEN_URL = "https://nid.naver.com/oauth2.0/token";
    private static final String USER_INFO_URL = "https://openapi.naver.com/v1/nid/me";

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;

    public NaverClient(
            @Value("${naver.client-id}") String clientId,
            @Value("${naver.client-secret}") String clientSecret) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public NaverUserInfoResponse.Profile getUserInfo(String authorizationCode, String state) {
        String naverAccessToken = requestAccessToken(authorizationCode, state);
        try {
            NaverUserInfoResponse userInfo = restClient.get()
                    .uri(USER_INFO_URL)
                    .header("Authorization", "Bearer " + naverAccessToken)
                    .retrieve()
                    .body(NaverUserInfoResponse.class);
            if (userInfo == null || userInfo.profile() == null || !StringUtils.hasText(userInfo.profile().id())) {
                log.warn("Naver user info is empty: resultCode={}", userInfo == null ? null : userInfo.resultCode());
                throw naverFailed();
            }
            return userInfo.profile();
        } catch (RestClientException e) {
            log.warn("Naver user info request failed: {}", e.getMessage());
            throw naverFailed();
        }
    }

    private String requestAccessToken(String authorizationCode, String state) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("code", authorizationCode);
        form.add("state", state);
        try {
            NaverTokenResponse token = restClient.post()
                    .uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(NaverTokenResponse.class);
            if (token == null || !StringUtils.hasText(token.accessToken())) {
                // 네이버는 실패해도 200으로 응답하고 error에 이유를 담을 수 있어서 여기서 확인
                log.warn("Naver token request failed: error={}, description={}",
                        token == null ? null : token.error(), token == null ? null : token.errorDescription());
                throw naverFailed();
            }
            return token.accessToken();
        } catch (RestClientResponseException e) {
            log.warn("Naver token request failed: status={}, body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw naverFailed();
        } catch (RestClientException e) {
            log.warn("Naver token request failed: {}", e.getMessage());
            throw naverFailed();
        }
    }

    private static CustomException naverFailed() {
        return new CustomException(HttpStatus.UNAUTHORIZED, "네이버 인증에 실패했습니다. 다시 시도해 주세요.");
    }
}
