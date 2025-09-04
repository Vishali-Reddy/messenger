package com.webSocketSTOMP.controller;

import com.webSocketSTOMP.dto.ApiResponse;
import com.webSocketSTOMP.dto.CreateGroupRequest;
import com.webSocketSTOMP.dto.GroupDto;
import com.webSocketSTOMP.dto.MemberChangeRequest;
import com.webSocketSTOMP.service.GroupService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups")
public class GroupController {

    private final GroupService groupService;
    public GroupController(GroupService groupService) { this.groupService = groupService; }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<GroupDto>> create(@RequestBody CreateGroupRequest req) {
        ApiResponse<GroupDto> res = groupService.createGroup(req);
        return ResponseEntity.status(res.isSuccess() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(res);
    }

    @PostMapping("/members/add")
    public ResponseEntity<ApiResponse<GroupDto>> addMember(@RequestBody MemberChangeRequest req) {
        ApiResponse<GroupDto> res = groupService.addMember(req);
        return ResponseEntity.status(res.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(res);
    }

    @PostMapping("/members/remove")
    public ResponseEntity<ApiResponse<GroupDto>> removeMember(@RequestBody MemberChangeRequest req) {
        ApiResponse<GroupDto> res = groupService.removeMember(req);
        return ResponseEntity.status(res.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(res);
    }

    @GetMapping("/{groupName}")
    public ResponseEntity<ApiResponse<GroupDto>> get(@PathVariable String groupName) {
        return ResponseEntity.ok(groupService.getGroup(groupName));
    }

    @DeleteMapping("/{groupName}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String groupName,
                                                    @RequestParam String actorUsername) {
        ApiResponse<Void> res = groupService.deleteGroup(groupName, actorUsername);
        return ResponseEntity.status(res.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(res);
    }
}

