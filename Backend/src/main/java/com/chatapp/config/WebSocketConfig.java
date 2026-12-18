package com.chatapp.config;

import com.chatapp.entity.User;
import com.chatapp.repository.UserRepository;
import com.chatapp.security.JwtChannelInterceptor;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${cors.allowed-origins}")
    private String[] allowedOrigins;

    private final JwtChannelInterceptor jwtChannelInterceptor;

    public WebSocketConfig(JwtChannelInterceptor jwtChannelInterceptor) {
        this.jwtChannelInterceptor = jwtChannelInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(allowedOrigins)
                .setHandshakeHandler(new DefaultHandshakeHandler())
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic", "/queue", "/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtChannelInterceptor);
    }

    @Component
    public static class WebSocketEventListener {

        private final SimpMessagingTemplate template;
        private final UserRepository userRepo;

        private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();
        private final Map<String, Set<String>> userSessions = new ConcurrentHashMap<>();

        public WebSocketEventListener(SimpMessagingTemplate template, UserRepository userRepo) {
            this.template = template;
            this.userRepo = userRepo;
        }

        @EventListener
        public void handleWebSocketConnectListener(SessionConnectEvent event) {
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
            String sessionId = accessor.getSessionId();
            if (sessionId == null || accessor.getUser() == null) {
                return;
            }

            String email = accessor.getUser().getName().trim().toLowerCase();
            sessionUserMap.put(sessionId, email);

            boolean firstSession;
            synchronized (userSessions) {
                Set<String> sessions = userSessions.computeIfAbsent(email, key -> ConcurrentHashMap.newKeySet());
                firstSession = sessions.isEmpty();
                sessions.add(sessionId);
            }

            if (!firstSession) {
                return;
            }

            User user = userRepo.findByEmail(email);
            if (user == null) {
                return;
            }
            user.setOnline(true);
            userRepo.save(user);
            template.convertAndSend("/topic/status", Map.of("email", email, "isOnline", true));
        }

        @EventListener
        public void handleDisconnect(SessionDisconnectEvent event) {
            String sessionId = event.getSessionId();
            String email = sessionUserMap.remove(sessionId);
            if (email == null) {
                return;
            }

            boolean lastSession;
            synchronized (userSessions) {
                Set<String> sessions = userSessions.get(email);
                if (sessions == null) {
                    return;
                }
                sessions.remove(sessionId);
                lastSession = sessions.isEmpty();
                if (lastSession) {
                    userSessions.remove(email);
                }
            }

            if (!lastSession) {
                return;
            }

            User user = userRepo.findByEmail(email);
            if (user == null) {
                return;
            }
            user.setOnline(false);
            LocalDateTime lastSeenUtc = LocalDateTime.now(ZoneOffset.UTC);
            user.setLastSeen(lastSeenUtc);
            userRepo.save(user);

            Map<String, Object> status = new HashMap<>();
            status.put("email", email);
            status.put("isOnline", false);
            status.put("lastSeen", lastSeenUtc.atOffset(ZoneOffset.UTC).toString());
            template.convertAndSend("/topic/status", status);
        }
    }
}
