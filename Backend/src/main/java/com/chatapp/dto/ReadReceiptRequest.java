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
public class ReadReceiptRequest {

    @Size(max = 255)
    private String sender;

    @NotBlank
    @Email
    @Size(max = 255)
    private String receiver;

    @Size(max = 30)
    private String status;
}
