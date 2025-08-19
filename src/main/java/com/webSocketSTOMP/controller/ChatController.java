package com.webSocketSTOMP.controller;

import com.webSocketSTOMP.entity.ChatMessage;
import com.webSocketSTOMP.repository.ChatMessageRepository;
import com.webSocketSTOMP.service.UserService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;

@Controller
public class ChatController {

    UserService userService;

    ChatMessageRepository chatRepository;

    private SimpMessagingTemplate messagingTemplate;

    public ChatController(UserService userService, ChatMessageRepository chatRepository, SimpMessagingTemplate messagingTemplate) {
        this.userService = userService;
        this.chatRepository = chatRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.addUser") //websocket destination
    @SendTo("/topic/public") //channel
    public ChatMessage addUser(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor){
        if(userService.userExists(chatMessage.getSender())){
            //store username in session
            headerAccessor.getSessionAttributes().put("userName", chatMessage.getSender());
            userService.setUserOnlineStatus(chatMessage.getSender(), true);

            System.out.println("user added successfully "+chatMessage.getSender()+" with session id"
            +headerAccessor.getSessionId());

            chatMessage.setTimeStamp(LocalDateTime.now());
            if(chatMessage.getContent()==null){
                chatMessage.setContent("");
            }
            return chatRepository.save(chatMessage);
        }
        return null;
    }

    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessage sendMessage(@Payload ChatMessage chatMessage){
        System.out.println("Received message from: " + chatMessage.getSender() + ", content: " + chatMessage.getContent());
        if(userService.userExists(chatMessage.getSender())){
             if(chatMessage.getTimeStamp()==null){
                 chatMessage.setTimeStamp(LocalDateTime.now());
             }

             if(chatMessage.getContent()==null){
                 chatMessage.setContent("");
             }
             return chatRepository.save(chatMessage);
        }
        return null;
    }

//    @MessageMapping("/chat.setPrivateMessage")
////    @SendTo
//    public void sendPrivateMessage(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor){
//        if(userService.userExists(chatMessage.getSender()) && userService.userExists(chatMessage.getRecipient())){
//            if(chatMessage.getTimeStamp()==null){
//                chatMessage.setTimeStamp(LocalDateTime.now());
//            }
//
//            if(chatMessage.getContent()==null){
//                chatMessage.setContent("");
//            }
//
//            chatMessage.setType(ChatMessage.MessageType.PRIVATE_MESSAGE);
//
//            ChatMessage saveMessage = chatRepository.save(chatMessage);
//            System.out.println("message saved successfully "+saveMessage.getId());
//
//            try {
////                String recipientDestination = "/user/" + chatMessage.getRecipient() + "/queue/private";
////                System.out.println("Sending message to recipient destination" + recipientDestination);
////                messagingTemplate.convertAndSend(recipientDestination, saveMessage);
//
//                messagingTemplate.convertAndSendToUser(chatMessage.getRecipient(), "/queue/private", saveMessage);
//                messagingTemplate.convertAndSendToUser(chatMessage.getSender(), "/queue/private", saveMessage);
//
//
//                String senderDestination = "/user/" + chatMessage.getSender() + "/queue/private";
//                System.out.println("Sending message to sender destination" + senderDestination);
//                messagingTemplate.convertAndSend(senderDestination, saveMessage);
//
//            } catch (Exception e) {
//                System.out.println("Error occurred while sending the message"+e.getMessage());
//                e.printStackTrace();
//            }
//        }
//        else{
//            System.out.println("Error: Sender "+chatMessage.getSender()+"or recipient "+chatMessage.getRecipient()+"does not exist");
//        }
//    }

//    @MessageMapping("/chat.setPrivateMessage")
//    public void sendPrivateMessage(@Payload ChatMessage chatMessage) {
//        if (userService.userExists(chatMessage.getSender()) &&
//                userService.userExists(chatMessage.getRecipient())) {
//
//            if (chatMessage.getTimeStamp() == null) {
//                chatMessage.setTimeStamp(LocalDateTime.now());
//            }
//
//            if (chatMessage.getContent() == null) {
//                chatMessage.setContent("");
//            }
//
//            chatMessage.setType(ChatMessage.MessageType.PRIVATE_MESSAGE);
//
//            ChatMessage savedMessage = chatRepository.save(chatMessage);
//            System.out.println("Message saved successfully: " + savedMessage.getId());
//
//            // ✅ Send to recipient
//            messagingTemplate.convertAndSendToUser(
//                    chatMessage.getRecipient(),
//                    "/queue/private",
//                    savedMessage
//            );
//
//            // ✅ Send to sender so they see their own message instantly
//            messagingTemplate.convertAndSendToUser(
//                    chatMessage.getSender(),
//                    "/queue/private",
//                    savedMessage
//            );
//        } else {
//            System.out.println("Error: Sender or recipient does not exist");
//        }
//    }


@MessageMapping("/chat.setPrivateMessage")
public void sendPrivateMessage(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor){
    if(userService.userExists(chatMessage.getSender()) && userService.userExists(chatMessage.getRecipient())){
        if(chatMessage.getTimeStamp()==null){
            chatMessage.setTimeStamp(LocalDateTime.now());
        }

        if(chatMessage.getContent()==null){
            chatMessage.setContent("");
        }

        chatMessage.setType(ChatMessage.MessageType.PRIVATE_MESSAGE);

        ChatMessage saveMessage = chatRepository.save(chatMessage);
        System.out.println("message saved successfully "+saveMessage.getId());

        try {
//            messagingTemplate.convertAndSendToUser(chatMessage.getRecipient(), "/queue/private", saveMessage);
            messagingTemplate.convertAndSendToUser(chatMessage.getRecipient(), "/queue/private", chatMessage);
//            messagingTemplate.convertAndSendToUser(chatMessage.getSender(), "/queue/private", saveMessage);
            messagingTemplate.convertAndSendToUser(chatMessage.getSender(), "/queue/private", chatMessage);
        } catch (Exception e) {
            System.out.println("Error occurred while sending the message"+e.getMessage());
            e.printStackTrace();
        }
    } else {
        System.out.println("Error: Sender "+chatMessage.getSender()+" or recipient "+chatMessage.getRecipient()+" does not exist");
    }
}


}
