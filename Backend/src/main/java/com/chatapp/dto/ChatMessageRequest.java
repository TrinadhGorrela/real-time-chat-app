package com.chatapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageRequest {

    @NotBlank
    @Email
    @Size(max = 255)
    private String receiver;

    @Size(max = 10000)
    private String content;

    @Size(max = 30)
    private String messageType;

    @Size(max = 512)
    private String fileUrl;

    @Size(max = 255)
    private String fileName;

    private Long fileSize;
}
