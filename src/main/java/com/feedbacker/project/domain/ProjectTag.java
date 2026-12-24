package com.feedbacker.project.domain;


import static com.feedbacker.project.domain.ProjectTagGroup.*;

public enum ProjectTag {

    // 플랫폼
    WEB("웹", PLATFORM),
    APP("앱", PLATFORM),
    PLATFORM_OTHER("기타", PLATFORM),

    // 서비스 분야 — 기존 코드 유지
    PRODUCTIVITY("생산성", SERVICE_FIELD),
    COMMERCE("커머스", SERVICE_FIELD),
    FINTECH("금융 · 핀테크", SERVICE_FIELD),
    EDUCATION("교육", SERVICE_FIELD),
    HEALTHCARE("헬스케어", SERVICE_FIELD),
    CONTENT_MEDIA("콘텐츠 · 미디어", SERVICE_FIELD),
    LIFESTYLE("라이프스타일", SERVICE_FIELD),
    SOCIAL_COMMUNITY("소셜 · 커뮤니티", SERVICE_FIELD),
    PETS("반려동물", SERVICE_FIELD),
    CAREER("채용 · 커리어", SERVICE_FIELD),
    TRAVEL("여행 · 관광", SERVICE_FIELD),
    MOBILITY("모빌리티 · 교통", SERVICE_FIELD),
    FOOD("음식 · 식품", SERVICE_FIELD),
    MARKETING("마케팅 · 광고", SERVICE_FIELD),
    GAME("게임", SERVICE_FIELD),
    SPORTS("스포츠", SERVICE_FIELD),
    REAL_ESTATE("부동산 · 주거", SERVICE_FIELD),

    // 기술/주제
    AI_ML("AI · ML", TECHNOLOGY_TOPIC),
    DATA("데이터", TECHNOLOGY_TOPIC),
    CLOUD("클라우드", TECHNOLOGY_TOPIC),
    CHATBOT("챗봇", TECHNOLOGY_TOPIC),
    SECURITY("보안", TECHNOLOGY_TOPIC),
    UXUI("UXUI", TECHNOLOGY_TOPIC),
    LOW_CODE_NO_CODE("노코드 · 로우코드", TECHNOLOGY_TOPIC),
    LOCATION_BASED("위치 기반", TECHNOLOGY_TOPIC),
    COMMUNITY("커뮤니티", TECHNOLOGY_TOPIC),
    GAMIFICATION("게이미피케이션", TECHNOLOGY_TOPIC),
    SCHEDULING("일정 관리", TECHNOLOGY_TOPIC),
    COLLABORATION("협업", TECHNOLOGY_TOPIC),
    AUTOMATION("자동화", TECHNOLOGY_TOPIC);

    private final String displayName;
    private final ProjectTagGroup group;

    ProjectTag(String displayName, ProjectTagGroup group) {
        this.displayName = displayName;
        this.group = group;
    }

    public String getDisplayName() {
        return displayName;
    }
    public ProjectTagGroup getGroup() {
        return group;
    }
}
