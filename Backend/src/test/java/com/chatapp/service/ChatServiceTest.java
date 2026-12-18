package com.chatapp.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chatapp.entity.Message;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.repository.MessageRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private SimpMessagingTemplate simpMessagingTemplate;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private FileService fileService;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService();
        AccessService accessService = new AccessService(null, null);
        ReflectionTestUtils.setField(chatService, "simpMessagingTemplate", simpMessagingTemplate);
        ReflectionTestUtils.setField(chatService, "messageRepository", messageRepository);
        ReflectionTestUtils.setField(chatService, "fileService", fileService);
        ReflectionTestUtils.setField(chatService, "accessService", accessService);
    }

    @Test
    void rejectsReceiverDeletingSendersMessage() {
        Message message = new Message();
        message.setId(42L);
        message.setSender("alice@example.com");
        message.setReceiver("bob@example.com");
        when(messageRepository.findById(42L)).thenReturn(Optional.of(message));

        assertThrows(ForbiddenException.class, () -> chatService.deleteMessage("bob@example.com", 42L));
        verify(messageRepository, never()).delete(message);
    }

    @Test
    void allowsSenderToDeleteOwnMessage() {
        Message message = new Message();
        message.setId(42L);
        message.setSender("alice@example.com");
        message.setReceiver("bob@example.com");
        when(messageRepository.findById(42L)).thenReturn(Optional.of(message));

        assertTrue(chatService.deleteMessage("alice@example.com", 42L));
        verify(messageRepository).delete(message);
    }
}
