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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Data
@Entity
@Table(
        name = "contacts",
        uniqueConstraints = @UniqueConstraint(name = "uk_contacts_pair", columnNames = {"user_email", "friend_email"}),
        indexes = @Index(name = "idx_contacts_user_status", columnList = "user_email, status"))
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false, length = 255)
    private String userEmail;

    @Column(name = "friend_email", nullable = false, length = 255)
    private String friendEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContactStatus status;

    @PrePersist
    public void normalize() {
        if (userEmail != null) {
            userEmail = userEmail.trim().toLowerCase();
        }
        if (friendEmail != null) {
            friendEmail = friendEmail.trim().toLowerCase();
        }
    }
}
