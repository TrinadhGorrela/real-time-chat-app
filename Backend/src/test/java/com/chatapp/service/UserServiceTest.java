package com.chatapp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.chatapp.entity.User;
import com.chatapp.repository.ContactRepository;
import com.chatapp.repository.MessageRepository;
import com.chatapp.repository.UserRepository;
import com.chatapp.security.JwtUtil;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AccessService accessService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                contactRepository,
                messageRepository,
                jwtUtil,
                passwordEncoder,
                authenticationManager,
                accessService);
    }

    @Test
    void checkStatusFormatsLastSeenAsUtcWithZ() {
        User friend = new User();
        friend.setEmail("bob@example.com");
        friend.setOnline(false);
        friend.setLastSeen(LocalDateTime.of(2026, 12, 18, 11, 45, 0));

        when(accessService.normalizeEmail("bob@example.com")).thenReturn("bob@example.com");
        when(userRepository.findByEmail("bob@example.com")).thenReturn(friend);

        Map<String, Object> status = userService.checkStatus("alice@example.com", "bob@example.com");

        assertEquals("bob@example.com", status.get("email"));
        assertFalse((Boolean) status.get("isOnline"));
        assertTrue(status.get("lastSeen").toString().endsWith("Z"));
        assertEquals("2026-12-18T11:45Z", status.get("lastSeen"));
    }
}
