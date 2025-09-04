package com.webSocketSTOMP.controller;

import com.webSocketSTOMP.entity.ChatMessage;
import com.webSocketSTOMP.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/messages") // base path for all message APIs
public class MessageController {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    /**
     * ✅ Fetch previous private messages between two users
     */
    @GetMapping("/private")
    public ResponseEntity<List<ChatMessage>> getPrivateMessages(
            @RequestParam String user1,
            @RequestParam String user2) {

        List<ChatMessage> messages = chatMessageRepository
                .findPrivateMessagesBetweenTwoUsers(user1, user2);

        return ResponseEntity.ok(messages);
    }

    /**
     * ✅ Fetch previous group messages by groupId
     */
    @GetMapping("/group/{groupName}")
    public ResponseEntity<List<ChatMessage>> getGroupMessages(
            @PathVariable String groupName) {

        List<ChatMessage> messages = chatMessageRepository
                .findByGroupIdOrderByTimestampAsc(groupName);

        return ResponseEntity.ok(messages);
    }
}

