package com.webSocketSTOMP.service;

import com.webSocketSTOMP.client.UserServiceClient;
import com.webSocketSTOMP.dto.*;
import com.webSocketSTOMP.entity.ChatGroup;
import com.webSocketSTOMP.entity.GroupMember;
import com.webSocketSTOMP.repository.ChatGroupRepository;
import com.webSocketSTOMP.repository.GroupMemberRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class GroupService {

    static final Logger log  = LoggerFactory.getLogger(GroupService.class);
    private static final Set<String> MANAGER_ROLES =
            Set.of("SUPERADMIN","ADMIN","TEAMLEAD");

    private final ChatGroupRepository groupRepo;
    private final GroupMemberRepository memberRepo;
    private final UserServiceClient userServiceClient;
    private final SimpMessagingTemplate messagingTemplate; // for WebSocket events (optional but handy)

    public GroupService(ChatGroupRepository groupRepo,
                        GroupMemberRepository memberRepo,
                        UserServiceClient userServiceClient,
                        SimpMessagingTemplate messagingTemplate) {
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
        this.userServiceClient = userServiceClient;
        this.messagingTemplate = messagingTemplate;
    }

    public ApiResponse<GroupDto> createGroup(CreateGroupRequest req) {
        String groupName = req.getGroupName().trim();
        if (groupName.isEmpty()) return ApiResponse.fail("Group name required");
        if (groupRepo.existsByGroupName(groupName)) return ApiResponse.fail("Group already exists");

        UserDetailsDto actor = fetchActiveUser(req.getActorUsername());
        if (actor == null) return ApiResponse.fail("Actor not found/active");
        if (!canManage(actor)) return ApiResponse.fail("Insufficient privileges");

        ChatGroup g = new ChatGroup();
        g.setGroupName(groupName);
        g.setCreatedByUserId(actor.getUserId());
        g.setCreatedByUsername(actor.getUserName());
        g = groupRepo.save(g);

        // Optionally add creator as member
        GroupMember m = new GroupMember();
        m.setGroup(g);
        m.setMemberUserId(actor.getUserId());
        m.setMemberUsername(actor.getUserName());
        memberRepo.save(m);

        GroupDto dto = toDto(g, membersUsernames(groupName));
        publishEvent(groupName, "GROUP_CREATED", actor.getUserName(), null);
        return ApiResponse.ok(dto, "Group created");
    }

    public ApiResponse<GroupDto> addMember(MemberChangeRequest req) {
        UserDetailsDto actor = fetchActiveUser(req.getActorUsername());
        if (actor == null) return ApiResponse.fail("Actor not found/active");
        if (!canManage(actor)) return ApiResponse.fail("Insufficient privileges");

        ChatGroup group = groupRepo.findByGroupName(req.getGroupName())
                .orElse(null);
        if (group == null || !group.isActive()) return ApiResponse.fail("Group not found or inactive");

        UserDetailsDto member = fetchActiveUser(req.getMemberUsername());
        if (member == null) return ApiResponse.fail("Member not found/active");

        if (memberRepo.existsByGroup_GroupNameAndMemberUserId(group.getGroupName(), member.getUserId()))
            return ApiResponse.fail("User already in group");

        GroupMember gm = new GroupMember();
        gm.setGroup(group);
        gm.setMemberUserId(member.getUserId());
        gm.setMemberUsername(member.getUserName());
        memberRepo.save(gm);

        GroupDto dto = toDto(group, membersUsernames(group.getGroupName()));
        publishEvent(group.getGroupName(), "MEMBER_ADDED", actor.getUserName(), member.getUserName());
        return ApiResponse.ok(dto, "Member added");
    }

    public ApiResponse<GroupDto> removeMember(MemberChangeRequest req) {
        UserDetailsDto actor = fetchActiveUser(req.getActorUsername());
        if (actor == null) return ApiResponse.fail("Actor not found/active");
        if (!canManage(actor)) return ApiResponse.fail("Insufficient privileges");

        ChatGroup group = groupRepo.findByGroupName(req.getGroupName())
                .orElse(null);
        if (group == null || !group.isActive()) return ApiResponse.fail("Group not found or inactive");

        UserDetailsDto member = fetchActiveUser(req.getMemberUsername());
        if (member == null) return ApiResponse.fail("Member not found/active");

        if (!memberRepo.existsByGroup_GroupNameAndMemberUserId(group.getGroupName(), member.getUserId()))
            return ApiResponse.fail("User is not a member");

        memberRepo.deleteByGroup_GroupNameAndMemberUserId(group.getGroupName(), member.getUserId());

        GroupDto dto = toDto(group, membersUsernames(group.getGroupName()));
        publishEvent(group.getGroupName(), "MEMBER_REMOVED", actor.getUserName(), member.getUserName());
        return ApiResponse.ok(dto, "Member removed");
    }

    public ApiResponse<GroupDto> getGroup(String groupName) {
        ChatGroup group = groupRepo.findByGroupName(groupName).orElse(null);
        if (group == null) return ApiResponse.fail("Group not found");
        GroupDto dto = toDto(group, membersUsernames(groupName));
        return ApiResponse.ok(dto, "OK");
    }

    public ApiResponse<Void> deleteGroup(String groupName, String actorUsername) {
        UserDetailsDto actor = fetchActiveUser(actorUsername);
        if (actor == null) return ApiResponse.fail("Actor not found/active");
        if (!canManage(actor)) return ApiResponse.fail("Insufficient privileges");

        ChatGroup group = groupRepo.findByGroupName(groupName).orElse(null);
        if (group == null) return ApiResponse.fail("Group not found");

        // soft delete (toggle active) OR hard delete
        group.setActive(false);
        // groupRepo.delete(group); // if you prefer hard delete
        publishEvent(groupName, "GROUP_DELETED", actor.getUserName(), null);
        return ApiResponse.ok(null, "Group deleted");
    }

    // ---------- helpers ----------
    private UserDetailsDto fetchActiveUser(String username) {
        if (username == null || username.isBlank()) {
            log.info("Username is null/blank, skipping Feign call");
            return null;
        }

        try {
            ApiResponse<UserDetailsDto> res = userServiceClient.getUserByUsername(username);
            if (res == null) {
                log.info("Feign response is NULL for username={}", username);
                return null;
            }

            UserDetailsDto u = res.getData();

            log.info("Fetched user={}", u);

            if (u == null) {
                log.info("User not found in response for username={}", username);
                return null;
            }

            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) {
                log.info("User is not ACTIVE. Status={}", u.getStatus());
                return null;
            }

            return u;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }



    private boolean canManage(UserDetailsDto actor) {
        if (actor == null || actor.getRoles() == null) return false;
        return actor.getRoles().stream().anyMatch(MANAGER_ROLES::contains);
    }

    private List<String> membersUsernames(String groupName) {
        return memberRepo.findByGroup_GroupName(groupName)
                .stream().map(GroupMember::getMemberUsername).sorted().toList();
    }

    private GroupDto toDto(ChatGroup g, List<String> members) {
        GroupDto dto = new GroupDto();
        dto.setGroupName(g.getGroupName());
        dto.setCreatedByUsername(g.getCreatedByUsername());
        dto.setActive(g.isActive());
        dto.setMembers(members);
        dto.setMembersCount(members.size());
        dto.setCreatedAt(g.getCreatedAt() != null ? g.getCreatedAt().toString() : null);
        return dto;
    }

    private void publishEvent(String groupName, String type, String actor, String subject) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", type != null ? type : "UNKNOWN");
        payload.put("group", groupName != null ? groupName : "UNKNOWN_GROUP");
        payload.put("actor", actor != null ? actor : "SYSTEM");
        payload.put("subject", subject != null ? subject : "N/A");
        payload.put("ts", Instant.now().toString());

        messagingTemplate.convertAndSend("/topic/group/" + groupName, payload);
    }

}

