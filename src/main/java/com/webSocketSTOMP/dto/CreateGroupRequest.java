package com.webSocketSTOMP.dto;

public class CreateGroupRequest {
    private String groupName;
    private String actorUsername; // creator userName
    // optional: description


    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public void setActorUsername(String actorUsername) {
        this.actorUsername = actorUsername;
    }
}
