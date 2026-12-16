package com.chatapp.controller;

import com.chatapp.dto.ChatMessageRequest;
import com.chatapp.dto.FriendEmailRequest;
import com.chatapp.dto.MessageResponse;
import com.chatapp.dto.ReadReceiptRequest;
import com.chatapp.dto.TypingRequest;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.service.ChatService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    @Autowired
    private ChatService chatService;

    @MessageMapping("/chat")
    public void sendMessage(@Valid @Payload ChatMessageRequest request, Principal principal) {
        chatService.processAndSendMessage(principalEmail(principal), request);
    }

    @MessageMapping("/chat.readMessage")
    public void sendReadReceipt(@Valid @Payload ReadReceiptRequest request, Principal principal) {
        chatService.processReadReceipt(principalEmail(principal), request);
    }

    @GetMapping("/chatapp/messages/{user1}/{user2}")
    public List<MessageResponse> getChatHistory(
            @PathVariable String user1,
            @PathVariable String user2,
            Principal principal) {
        return chatService.getChatHistory(principalEmail(principal), user1, user2);
    }

    @DeleteMapping("/chatapp/message/{id}")
    public ResponseEntity<Void> deleteMessage(@PathVariable Long id, Principal principal) {
        boolean deleted = chatService.deleteMessage(principalEmail(principal), id);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @MessageMapping("/chat.typing")
    public void sendTypingStatus(@Valid @Payload TypingRequest request, Principal principal) {
        chatService.processTypingStatus(principalEmail(principal), request);
    }

    @PostMapping("/chatapp/clear-chat")
    public ResponseEntity<?> clearChat(
            @Valid @RequestBody FriendEmailRequest request,
            Principal principal) {
        chatService.clearChat(principalEmail(principal), request.getFriend());
        return ResponseEntity.ok(Map.of("message", "Chat cleared successfully"));
    }

    private String principalEmail(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new ForbiddenException("Authentication required");
        }
        return principal.getName();
    }
}
