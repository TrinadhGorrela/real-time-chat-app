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
public class TypingRequest {

    @Size(max = 255)
    private String sender;

    @NotBlank
    @Email
    @Size(max = 255)
    private String receiver;

    @NotBlank
    @Size(max = 10)
    private String isTyping;
}
