package com.chatapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "messages",
        indexes = {
                @Index(name = "idx_messages_pair_time", columnList = "sender, receiver, timestamp"),
                @Index(name = "idx_messages_receiver_time", columnList = "receiver, sender, timestamp")
        })
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String sender;

    @Column(nullable = false, length = 255)
    private String receiver;

    @Column(columnDefinition = "TEXT")
    private String content = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageStatus status = MessageStatus.SENT;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    private MessageType messageType = MessageType.TEXT;

    @Column(name = "file_url", length = 512)
    private String fileUrl = "";

    @Column(name = "file_name", length = 255)
    private String fileName = "";

    @Column(name = "file_size")
    private Long fileSize = 0L;

    @PrePersist
    public void prepare() {
        if (sender != null) {
            sender = sender.trim().toLowerCase();
        }
        if (receiver != null) {
            receiver = receiver.trim().toLowerCase();
        }
        if (content == null) {
            content = "";
        }
        if (status == null) {
            status = MessageStatus.SENT;
        }
        if (messageType == null) {
            messageType = MessageType.TEXT;
        }
        if (fileUrl == null) {
            fileUrl = "";
        }
        if (fileName == null) {
            fileName = "";
        }
        if (fileSize == null) {
            fileSize = 0L;
        }
        if (timestamp == null) {
            timestamp = LocalDateTime.now(ZoneOffset.UTC);
        }
    }

    public boolean isFileMessage() {
        return messageType != MessageType.TEXT;
    }
}
