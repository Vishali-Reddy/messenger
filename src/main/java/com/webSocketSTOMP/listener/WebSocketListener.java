package com.webSocketSTOMP.listener;

import com.webSocketSTOMP.client.UserServiceClient;
import com.webSocketSTOMP.dto.ApiResponse;
import com.webSocketSTOMP.dto.UserDetailsDto;
import com.webSocketSTOMP.entity.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Map;
import java.util.Objects;

@Component
@Slf4j
public class WebSocketListener {

    static final Logger log = LoggerFactory.getLogger(WebSocketListener.class);

    @Autowired
    private UserServiceClient userServiceClient;

    @Autowired
    private SimpMessagingTemplate simpMessagingTemplate;

    // ✅ Handle new connection
    @EventListener
    public void handleWebSocketConnectListener(SessionConnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String userName = headerAccessor.getFirstNativeHeader("username");

        if (userName == null || userName.isBlank()) {
            log.warn("Connection rejected: Missing username");
            return;
        }

        if (!userExists(userName)) {
            log.warn("Connection rejected: User not found → {}", userName);
            Objects.requireNonNull(headerAccessor.getSessionAttributes()).put("unauthorized", true);
            return;
        }

        // ✅ Authorized user
        Objects.requireNonNull(headerAccessor.getSessionAttributes()).put("userName", userName);
        log.info("User connected: {}", userName);
    }

    // ✅ Handle disconnect
    @EventListener
    public void handleWebsocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        Map<String, Object> sessionAttributes = headerAccessor.getSessionAttributes();
        if (sessionAttributes == null) return;

        String userName = (String) sessionAttributes.get("userName");
        Boolean unauthorized = (Boolean) sessionAttributes.get("unauthorized");

        if (Boolean.TRUE.equals(unauthorized)) {
            log.info("Unauthorized session disconnected");
            return;
        }

        if (userName != null) {
            ChatMessage chatMessage = new ChatMessage();
            chatMessage.setType(ChatMessage.MessageType.LEAVE);
            chatMessage.setSender(userName);

            simpMessagingTemplate.convertAndSend("/topic/public", chatMessage);
            log.info("User disconnected: {}", userName);
        }
    }

    private boolean userExists(String userName) {
        try {
            ApiResponse<UserDetailsDto> response = userServiceClient.getUserByUsername(userName);
            return response != null && response.getData() != null;
        } catch (Exception e) {
            log.error("Error while checking user existence for {}", userName, e);
            return false;
        }
    }
}
