package com.chatapp.service;

import com.chatapp.entity.ContactStatus;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.repository.ContactRepository;
import com.chatapp.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class AccessService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    public AccessService(ContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    public String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return email.trim().toLowerCase();
    }

    public void requireExistingUser(String email) {
        String normalized = normalizeEmail(email);
        if (userRepository.findByEmail(normalized) == null) {
            throw new UserService.UserNotFoundException("User not found");
        }
    }

    public void requireParticipant(String caller, String first, String second) {
        String normalizedCaller = normalizeEmail(caller);
        String normalizedFirst = normalizeEmail(first);
        String normalizedSecond = normalizeEmail(second);

        if (!normalizedCaller.equals(normalizedFirst) && !normalizedCaller.equals(normalizedSecond)) {
            throw new ForbiddenException("You are not a participant in this conversation");
        }
    }

    public void requireAcceptedFriendship(String first, String second) {
        String normalizedFirst = normalizeEmail(first);
        String normalizedSecond = normalizeEmail(second);

        if (normalizedFirst.equals(normalizedSecond)) {
            throw new ForbiddenException("Cannot message yourself");
        }
        if (!contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                normalizedFirst, normalizedSecond, ContactStatus.ACCEPTED)) {
            throw new ForbiddenException("You are not friends with this user");
        }
    }
}
