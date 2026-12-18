package com.chatapp.security;

import java.security.Principal;
import java.util.List;
import java.util.Set;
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

    private static final String PRIVATE_TOPIC_PREFIX = "/topic/private/";
    private static final String TYPING_TOPIC_PREFIX = "/topic/typing/";
    private static final String STATUS_TOPIC = "/topic/status";
    private static final Set<String> ALLOWED_SEND_DESTINATIONS = Set.of(
            "/app/chat",
            "/app/chat.typing",
            "/app/chat.readMessage");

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

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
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
                if (email == null || email.isBlank() || !jwtUtil.isTokenValid(token)) {
                    throw new AccessDeniedException("Invalid bearer token");
                }
            } catch (AccessDeniedException e) {
                throw e;
            } catch (Exception e) {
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
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            String principalEmail = requireAuthenticatedEmail(accessor.getUser());
            String destination = accessor.getDestination();
            if (!isAllowedSubscription(destination, principalEmail)) {
                throw new AccessDeniedException("Unauthorized subscription destination");
            }
        } else if (StompCommand.SEND.equals(command)) {
            requireAuthenticatedEmail(accessor.getUser());
            String destination = accessor.getDestination();
            if (destination == null || !ALLOWED_SEND_DESTINATIONS.contains(destination)) {
                throw new AccessDeniedException("Unauthorized message destination");
            }
        }

        return message;
    }

    private String requireAuthenticatedEmail(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        return principal.getName().trim().toLowerCase();
    }

    private boolean isAllowedSubscription(String destination, String principalEmail) {
        if (destination == null || destination.isBlank()) {
            return false;
        }
        if (STATUS_TOPIC.equals(destination)) {
            return true;
        }
        if (destination.startsWith(PRIVATE_TOPIC_PREFIX)) {
            String target = destination.substring(PRIVATE_TOPIC_PREFIX.length()).trim().toLowerCase();
            return !target.isEmpty() && target.equals(principalEmail);
        }
        if (destination.startsWith(TYPING_TOPIC_PREFIX)) {
            String target = destination.substring(TYPING_TOPIC_PREFIX.length()).trim().toLowerCase();
            return !target.isEmpty() && target.equals(principalEmail);
        }
        return false;
    }
}
