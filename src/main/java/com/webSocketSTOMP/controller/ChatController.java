package com.webSocketSTOMP.controller;

import com.webSocketSTOMP.client.UserServiceClient;
import com.webSocketSTOMP.dto.ApiResponse;
import com.webSocketSTOMP.dto.UserDetailsDto;
import com.webSocketSTOMP.dto.UserDto;
import com.webSocketSTOMP.entity.ChatGroup;
import com.webSocketSTOMP.entity.ChatMessage;
import com.webSocketSTOMP.repository.ChatGroupRepository;
import com.webSocketSTOMP.repository.ChatMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.PrivateKey;
import java.time.LocalDateTime;
import java.util.Optional;

@Controller
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatMessageRepository chatRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserServiceClient userServiceClient;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatGroupRepository chatGroupRepository;

    public ChatController(ChatMessageRepository chatRepository,
                          SimpMessagingTemplate messagingTemplate,
                          UserServiceClient userServiceClient,
                          ChatGroupRepository chatGroupRepository,
                          ChatMessageRepository chatMessageRepository) {
        this.chatRepository = chatRepository;
        this.messagingTemplate = messagingTemplate;
        this.userServiceClient = userServiceClient;
        this.chatMessageRepository = chatMessageRepository;
        this.chatGroupRepository = chatGroupRepository;
    }

    // ✅ Add user (on WebSocket connect)
    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public ChatMessage addUser(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor) {
        if (userExists(chatMessage.getSender())) {
            headerAccessor.getSessionAttributes().put("userName", chatMessage.getSender());
            log.info("User {} added successfully with session id {}", chatMessage.getSender(), headerAccessor.getSessionId());

            prepareMessage(chatMessage);
            return chatRepository.save(chatMessage);
        } else {
            sendErrorToUser(headerAccessor, "User does not exist: " + chatMessage.getSender());
            return null;
        }
    }

    // ✅ Public messages
    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessage sendMessage(@Payload ChatMessage chatMessage) {
        log.info("Received message from: {}, content: {}", chatMessage.getSender(), chatMessage.getContent());

        if (userExists(chatMessage.getSender())) {
            prepareMessage(chatMessage);
            return chatRepository.save(chatMessage);
        }
        return null;
    }

    // ✅ Private messages
    @MessageMapping("/chat.setPrivateMessage")
    public void sendPrivateMessage(@Payload ChatMessage chatMessage) {
        if (userExists(chatMessage.getSender()) && userExists(chatMessage.getRecipient())) {
            prepareMessage(chatMessage);
            chatMessage.setType(ChatMessage.MessageType.PRIVATE_MESSAGE);

            ChatMessage savedMessage = chatRepository.save(chatMessage);
            log.info("Private message saved successfully {}", savedMessage.getId());

            try {
                messagingTemplate.convertAndSend("/queue/private/" + chatMessage.getRecipient(), savedMessage);
                messagingTemplate.convertAndSend("/queue/private/" + chatMessage.getSender(), savedMessage);
            } catch (Exception e) {
                log.error("Error occurred while sending private message: {}", e.getMessage(), e);
            }
        } else {
            log.warn("Sender {} or recipient {} does not exist", chatMessage.getSender(), chatMessage.getRecipient());
        }
    }

    // ✅ Utility: Feign check
    private boolean userExists(String username) {
        try {
            ApiResponse<UserDetailsDto> response = userServiceClient.getUserByUsername(username);
            UserDetailsDto user = response != null ? response.getData() : null;

            return user != null && "ACTIVE".equalsIgnoreCase(user.getStatus());
        } catch (Exception e) {
            log.error("User service unavailable while checking {}", username, e);
            return false;
        }
    }

    // ✅ Utility: message preparation
    private void prepareMessage(ChatMessage chatMessage) {
        if (chatMessage.getTimeStamp() == null) {
            chatMessage.setTimeStamp(LocalDateTime.now());
        }
        if (chatMessage.getContent() == null) {
            chatMessage.setContent("");
        }
    }

    // ✅ Send error to frontend
    private void sendErrorToUser(SimpMessageHeaderAccessor headerAccessor, String message) {
        String sessionId = headerAccessor.getSessionId();
        messagingTemplate.convertAndSendToUser(sessionId, "/queue/errors", message);
    }

    @MessageMapping("/chat.sendGroupMessage")
    public void sendGroupMessage(@Payload ChatMessage chatMessage) {
        if (chatMessage.getGroupName() == null || chatMessage.getGroupName().isBlank()) {
            log.error("Group name missing in group message");
            return;
        }

        // ✅ Check if group exists
        Optional<ChatGroup> groupOpt = chatGroupRepository.findByGroupName(chatMessage.getGroupName());
        if (groupOpt.isEmpty()) {
            log.error("Group not found {}", chatMessage.getGroupName());
            return;
        }

        ChatGroup group = groupOpt.get();

        // ✅ Check if sender is part of group
        if (!group.getMembers().contains(chatMessage.getSender())) {
            log.error("Sender not part of group {}", chatMessage.getGroupName());
            return;
        }

        // ✅ Save the message
        chatMessage.setType(ChatMessage.MessageType.GROUP_MESSAGE);
        if (chatMessage.getTimeStamp() == null) {
            chatMessage.setTimeStamp(LocalDateTime.now());
        }
        ChatMessage savedMessage = chatMessageRepository.save(chatMessage);

        // ✅ Broadcast message to group topic
        messagingTemplate.convertAndSend("/topic/group/" + chatMessage.getGroupName(), savedMessage);
    }
}