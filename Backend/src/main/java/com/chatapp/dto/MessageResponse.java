package com.chatapp.dto;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {

    private Long id;
    private String sender;
    private String receiver;
    private String content;
    private String status;
    private OffsetDateTime timestamp;
    private String messageType;
    private String fileUrl;
    private String fileName;
    private Long fileSize;
}
