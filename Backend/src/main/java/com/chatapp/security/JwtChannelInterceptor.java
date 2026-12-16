package com.chatapp.security;

import java.util.List;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class JwtChannelInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;

    public JwtChannelInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        boolean wrapped = false;
        if (accessor == null) {
            accessor = StompHeaderAccessor.wrap(message);
            wrapped = true;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null) {
                authHeader = accessor.getFirstNativeHeader("authorization");
            }
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("Missing bearer token");
            }

            String token = authHeader.substring(7).trim();
            String email;
            try {
                email = jwtUtil.extractUsername(token);
            } catch (Exception e) {
                throw new AccessDeniedException("Invalid bearer token");
            }
            if (email == null || email.isBlank() || !jwtUtil.isTokenValid(token)) {
                throw new AccessDeniedException("Invalid bearer token");
            }

            if (!accessor.isMutable()) {
                accessor = StompHeaderAccessor.wrap(message);
                wrapped = true;
            }
            accessor.setUser(new UsernamePasswordAuthenticationToken(
                    email.trim().toLowerCase(), null, List.of()));
            if (wrapped) {
                return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
            }
        }

        return message;
    }
}
