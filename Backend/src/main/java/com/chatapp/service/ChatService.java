package com.chatapp.service;

import com.chatapp.dto.ChatMessageRequest;
import com.chatapp.dto.MessageResponse;
import com.chatapp.dto.ReadReceiptRequest;
import com.chatapp.dto.TypingRequest;
import com.chatapp.entity.Message;
import com.chatapp.entity.MessageStatus;
import com.chatapp.entity.MessageType;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.repository.MessageRepository;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    @Autowired
    private SimpMessagingTemplate simpMessagingTemplate;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private FileService fileService;

    @Autowired
    private AccessService accessService;

    @Transactional
    public void processAndSendMessage(String caller, ChatMessageRequest request) {
        String sender = accessService.normalizeEmail(caller);
        String receiver = accessService.normalizeEmail(request.getReceiver());
        accessService.requireAcceptedFriendship(sender, receiver);

        String storedFileUrl = fileService.normalizeStoredUrl(request.getFileUrl(), sender);
        MessageType type = MessageType.TEXT;
        String filename = "";
        if (!storedFileUrl.isBlank()) {
            filename = storedFileUrl.substring(storedFileUrl.lastIndexOf('/') + 1);
            type = fileService.getMessageType(filename);
        }

        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(request.getContent() == null ? "" : request.getContent());
        message.setFileUrl(storedFileUrl);
        message.setFileName(
                request.getFileName() == null || request.getFileName().isBlank()
                        ? filename
                        : request.getFileName());
        message.setFileSize(request.getFileSize() == null ? 0L : request.getFileSize());
        message.setMessageType(type);
        message.setStatus(MessageStatus.SENT);
        message.setTimestamp(LocalDateTime.now(ZoneOffset.UTC));

        Message saved = messageRepository.save(message);
        simpMessagingTemplate.convertAndSend(
                "/topic/private/" + saved.getReceiver(), toResponse(saved, saved.getReceiver()));
        simpMessagingTemplate.convertAndSend(
                "/topic/private/" + saved.getSender(), toResponse(saved, saved.getSender()));
    }

    public void processReadReceipt(String caller, ReadReceiptRequest request) {
        String reader = accessService.normalizeEmail(caller);
        String originalSender = accessService.normalizeEmail(request.getReceiver());
        accessService.requireAcceptedFriendship(originalSender, reader);

        messageRepository.markMessagesAsRead(originalSender, reader, MessageStatus.READ);
        simpMessagingTemplate.convertAndSend(
                "/topic/private/" + originalSender,
                Map.of("type", "READ_RECEIPT", "reader", reader));
    }

    public List<MessageResponse> getChatHistory(String caller, String user1, String user2) {
        String normalizedCaller = accessService.normalizeEmail(caller);
        String normalizedUser1 = accessService.normalizeEmail(user1);
        String normalizedUser2 = accessService.normalizeEmail(user2);
        accessService.requireParticipant(normalizedCaller, normalizedUser1, normalizedUser2);

        return messageRepository.findConversation(normalizedUser1, normalizedUser2)
                .stream()
                .map(message -> toResponse(message, normalizedCaller))
                .toList();
    }

    @Transactional
    public boolean deleteMessage(String caller, Long id) {
        String normalizedCaller = accessService.normalizeEmail(caller);
        return messageRepository.findById(id).map(message -> {
            if (!normalizedCaller.equals(accessService.normalizeEmail(message.getSender()))) {
                throw new ForbiddenException("Only the sender can delete this message");
            }
            if (message.getFileUrl() != null && !message.getFileUrl().isBlank()) {
                fileService.deleteByUrl(message.getFileUrl());
            }
            messageRepository.delete(message);
            return true;
        }).orElse(false);
    }

    public void processTypingStatus(String caller, TypingRequest request) {
        String sender = accessService.normalizeEmail(caller);
        String receiver = accessService.normalizeEmail(request.getReceiver());
        accessService.requireAcceptedFriendship(sender, receiver);

        simpMessagingTemplate.convertAndSend(
                "/topic/typing/" + receiver,
                Map.of(
                        "sender", sender,
                        "isTyping", "true".equalsIgnoreCase(request.getIsTyping())));
    }

    @Transactional
    public void clearChat(String caller, String friendEmail) {
        String myEmail = accessService.normalizeEmail(caller);
        String friend = accessService.normalizeEmail(friendEmail);
        accessService.requireExistingUser(friend);
        accessService.requireAcceptedFriendship(myEmail, friend);

        messageRepository.deleteConversation(myEmail, friend);
        log.info("Conversation cleared between {} and {}", myEmail, friend);
    }

    private MessageResponse toResponse(Message message, String viewerEmail) {
        return MessageResponse.builder()
                .id(message.getId())
                .sender(message.getSender())
                .receiver(message.getReceiver())
                .content(message.getContent())
                .status(message.getStatus() == null ? null : message.getStatus().name())
                .timestamp(toUtc(message.getTimestamp()))
                .messageType(message.getMessageType() == null ? null : message.getMessageType().name())
                .fileUrl(fileService.signUrl(message.getFileUrl(), viewerEmail))
                .fileName(message.getFileName())
                .fileSize(message.getFileSize())
                .build();
    }

    private OffsetDateTime toUtc(LocalDateTime timestamp) {
        return timestamp == null ? null : timestamp.atOffset(ZoneOffset.UTC);
    }
}
