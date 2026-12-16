package com.chatapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String name;
    private String email;

    @JsonProperty("isOnline")
    private boolean isOnline;

    private LocalDateTime lastSeen;
    private LocalDateTime lastMessageTime;
    private int unreadCount;
}
