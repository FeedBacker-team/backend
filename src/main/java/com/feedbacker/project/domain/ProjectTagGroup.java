package com.feedbacker.project.domain;

public enum ProjectTagGroup {

    PLATFORM("플랫폼"),
    SERVICE_FIELD("서비스 분야"),
    TECHNOLOGY_TOPIC("기술/주제");

    private final String displayName;

    ProjectTagGroup(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName(){
        return displayName;
    }

}
