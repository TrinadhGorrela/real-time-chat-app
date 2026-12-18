package com.chatapp.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class JwtChannelInterceptorTest {

    private JwtUtil jwtUtil;
    private JwtChannelInterceptor interceptor;
    private MessageChannel noopChannel;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        ReflectionTestUtils.setField(jwtUtil, "secret", secret);
        interceptor = new JwtChannelInterceptor(jwtUtil);
        noopChannel = (message, timeout) -> true;
    }

    @Test
    void setsPrincipalOnMutableConnectMessage() {
        String token = jwtUtil.generateToken("Alice@Example.com");
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<byte[]> connectMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(connectMessage, noopChannel);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);

        assertNotNull(resultAccessor.getUser());
        assertEquals("alice@example.com", resultAccessor.getUser().getName());
    }

    @Test
    void setsPrincipalOnImmutableConnectMessage() {
        String token = jwtUtil.generateToken("bob@example.com");
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        Message<byte[]> connectMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(connectMessage, noopChannel);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);

        assertNotNull(resultAccessor.getUser());
        assertEquals("bob@example.com", resultAccessor.getUser().getName());
    }

    @Test
    void rejectsConnectWithoutToken() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        Message<byte[]> connectMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(connectMessage, noopChannel));
    }

    @Test
    void rejectsConnectWithFileToken() {
        String fileToken = jwtUtil.generateFileToken("alice@example.com", "photo.png");
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + fileToken);
        accessor.setLeaveMutable(true);
        Message<byte[]> connectMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(connectMessage, noopChannel));
    }

    @Test
    void allowsOwnPrivateAndStatusSubscriptions() {
        UsernamePasswordAuthenticationToken alice =
                new UsernamePasswordAuthenticationToken("alice@example.com", null);

        for (String destination : new String[]{
            "/topic/private/alice@example.com",
            "/topic/typing/Alice@Example.com",
            "/topic/status"
        }) {
            StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
            accessor.setDestination(destination);
            accessor.setUser(alice);
            Message<byte[]> subMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
            assertNotNull(interceptor.preSend(subMessage, noopChannel));
        }
    }

    @Test
    void rejectsSubscribingToAnotherUsersTopics() {
        UsernamePasswordAuthenticationToken alice =
                new UsernamePasswordAuthenticationToken("alice@example.com", null);

        for (String destination : new String[]{
            "/topic/private/bob@example.com",
            "/topic/typing/bob@example.com",
            "/topic/other"
        }) {
            StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
            accessor.setDestination(destination);
            accessor.setUser(alice);
            Message<byte[]> subMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
            assertThrows(AccessDeniedException.class, () -> interceptor.preSend(subMessage, noopChannel));
        }
    }

    @Test
    void validatesSendDestinations() {
        UsernamePasswordAuthenticationToken alice =
                new UsernamePasswordAuthenticationToken("alice@example.com", null);

        StompHeaderAccessor allowed = StompHeaderAccessor.create(StompCommand.SEND);
        allowed.setDestination("/app/chat");
        allowed.setUser(alice);
        assertNotNull(interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], allowed.getMessageHeaders()), noopChannel));

        StompHeaderAccessor forbidden = StompHeaderAccessor.create(StompCommand.SEND);
        forbidden.setDestination("/topic/private/bob@example.com");
        forbidden.setUser(alice);
        assertThrows(AccessDeniedException.class, () -> interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], forbidden.getMessageHeaders()), noopChannel));
    }
}
