package com.chatapp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.chatapp.entity.ContactStatus;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.repository.ContactRepository;
import com.chatapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccessServiceTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccessService accessService;

    @Test
    void normalizesEmail() {
        assertEquals("user@example.com", accessService.normalizeEmail("  User@Example.COM  "));
    }

    @Test
    void rejectsNonParticipant() {
        assertThrows(
                ForbiddenException.class,
                () -> accessService.requireParticipant("outsider@example.com", "a@example.com", "b@example.com"));
    }

    @Test
    void acceptsParticipant() {
        accessService.requireParticipant("b@example.com", "a@example.com", "B@example.com");
    }

    @Test
    void rejectsNonFriend() {
        when(contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                "a@example.com", "b@example.com", ContactStatus.ACCEPTED)).thenReturn(false);

        assertThrows(
                ForbiddenException.class,
                () -> accessService.requireAcceptedFriendship("a@example.com", "b@example.com"));
    }

    @Test
    void acceptsFriend() {
        when(contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                "a@example.com", "b@example.com", ContactStatus.ACCEPTED)).thenReturn(true);

        accessService.requireAcceptedFriendship("a@example.com", "b@example.com");
    }
}
