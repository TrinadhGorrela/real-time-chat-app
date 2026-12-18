package com.chatapp.service;

import com.chatapp.dto.ContactRequestResponse;
import com.chatapp.dto.LoginRequest;
import com.chatapp.dto.RegisterRequest;
import com.chatapp.dto.UserResponse;
import com.chatapp.entity.Contact;
import com.chatapp.entity.ContactStatus;
import com.chatapp.entity.Message;
import com.chatapp.entity.MessageStatus;
import com.chatapp.entity.User;
import com.chatapp.repository.ContactRepository;
import com.chatapp.repository.MessageRepository;
import com.chatapp.repository.UserRepository;
import com.chatapp.security.JwtUtil;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final MessageRepository messageRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AccessService accessService;

    public UserService(
            UserRepository userRepository,
            ContactRepository contactRepository,
            MessageRepository messageRepository,
            JwtUtil jwtUtil,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            AccessService accessService) {
        this.userRepository = userRepository;
        this.contactRepository = contactRepository;
        this.messageRepository = messageRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.accessService = accessService;
    }

    public UserResponse registerUser(RegisterRequest request) {
        String email = accessService.normalizeEmail(request.getEmail());
        if (userRepository.findByEmail(email) != null) {
            throw new UserAlreadyExistsException("Email already exists");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        return toResponse(userRepository.save(user));
    }

    public Map<String, Object> authenticateUser(LoginRequest request) throws Exception {
        String email = accessService.normalizeEmail(request.getEmail());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword()));

        String token = jwtUtil.generateToken(email);
        User dbUser = userRepository.findByEmail(email);
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", Map.of("email", dbUser.getEmail(), "name", dbUser.getName()));
        return response;
    }

    @Transactional
    public void sendFriendRequest(String callerEmail, String targetEmail) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        String target = accessService.normalizeEmail(targetEmail);
        if (myEmail.equals(target)) {
            throw new InvalidOperationException("You cannot add yourself");
        }

        accessService.requireExistingUser(target);
        boolean exists = contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                myEmail, target, ContactStatus.PENDING)
                || contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                target, myEmail, ContactStatus.PENDING)
                || contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                myEmail, target, ContactStatus.ACCEPTED)
                || contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                target, myEmail, ContactStatus.ACCEPTED);
        if (exists) {
            throw new InvalidOperationException("Request already pending or you are already friends");
        }

        Contact pending = new Contact();
        pending.setUserEmail(target);
        pending.setFriendEmail(myEmail);
        pending.setStatus(ContactStatus.PENDING);
        contactRepository.save(pending);
    }

    public List<ContactRequestResponse> getPendingRequests(String email) {
        String normalized = accessService.normalizeEmail(email);
        return contactRepository.findByUserEmailAndStatus(normalized, ContactStatus.PENDING)
                .stream()
                .map(contact -> new ContactRequestResponse(
                        contact.getId(),
                        contact.getFriendEmail(),
                        contact.getStatus().name()))
                .toList();
    }

    @Transactional
    public boolean acceptRequest(String callerEmail, Long requestId) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        Contact request = contactRepository.findById(requestId).orElse(null);
        if (request == null
                || request.getStatus() != ContactStatus.PENDING
                || !accessService.normalizeEmail(request.getUserEmail()).equals(myEmail)) {
            return false;
        }

        request.setStatus(ContactStatus.ACCEPTED);
        contactRepository.save(request);

        String friendEmail = accessService.normalizeEmail(request.getFriendEmail());
        if (!contactRepository.existsByUserEmailAndFriendEmailAndStatus(
                friendEmail, myEmail, ContactStatus.ACCEPTED)) {
            Contact reverse = new Contact();
            reverse.setUserEmail(friendEmail);
            reverse.setFriendEmail(myEmail);
            reverse.setStatus(ContactStatus.ACCEPTED);
            contactRepository.save(reverse);
        }
        return true;
    }

    public List<UserResponse> getContacts(String callerEmail) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        List<Contact> contacts = contactRepository.findByUserEmailAndStatus(myEmail, ContactStatus.ACCEPTED);
        List<String> friendEmails = contacts.stream()
                .map(Contact::getFriendEmail)
                .map(email -> email.trim().toLowerCase())
                .collect(Collectors.toList());
        if (friendEmails.isEmpty()) {
            return List.of();
        }

        Map<String, LocalDateTime> lastMessages = new HashMap<>();
        for (Message message : messageRepository.findLatestConversations(myEmail)) {
            String other = myEmail.equals(message.getSender()) ? message.getReceiver() : message.getSender();
            lastMessages.putIfAbsent(other, message.getTimestamp());
        }

        Map<String, Integer> unreadCounts = new HashMap<>();
        for (Object[] row : messageRepository.countUnreadBySender(myEmail, MessageStatus.READ)) {
            unreadCounts.put((String) row[0], ((Number) row[1]).intValue());
        }

        return userRepository.findByEmailIn(friendEmails).stream()
                .map(user -> {
                    UserResponse response = toResponse(user);
                    response.setLastMessageTime(toUtc(lastMessages.get(user.getEmail())));
                    response.setUnreadCount(unreadCounts.getOrDefault(user.getEmail(), 0));
                    return response;
                })
                .toList();
    }

    @Transactional
    public void deleteContact(String callerEmail, String friendEmail) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        String friend = accessService.normalizeEmail(friendEmail);

        List<Contact> forward = contactRepository.findByUserEmailAndFriendEmail(myEmail, friend);
        List<Contact> reverse = contactRepository.findByUserEmailAndFriendEmail(friend, myEmail);
        if (!forward.isEmpty()) {
            contactRepository.deleteAll(forward);
        }
        if (!reverse.isEmpty()) {
            contactRepository.deleteAll(reverse);
        }
        log.info("Contact removed between {} and {}", myEmail, friend);
    }

    @Transactional
    public boolean declineRequest(String callerEmail, Long requestId) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        Contact request = contactRepository.findById(requestId).orElse(null);
        if (request == null
                || request.getStatus() != ContactStatus.PENDING
                || !accessService.normalizeEmail(request.getUserEmail()).equals(myEmail)) {
            return false;
        }
        contactRepository.delete(request);
        return true;
    }

    public Map<String, Object> checkStatus(String callerEmail, String email) {
        String normalized = accessService.normalizeEmail(email);
        accessService.requireAcceptedFriendship(callerEmail, normalized);
        User user = userRepository.findByEmail(normalized);
        if (user == null) {
            return null;
        }

        Map<String, Object> response = new HashMap<>();
        response.put("email", user.getEmail());
        response.put("isOnline", user.isOnline());
        response.put("lastSeen", user.getLastSeen() != null ? user.getLastSeen().atOffset(ZoneOffset.UTC).toString() : null);
        return response;
    }

    public void updatePassword(String callerEmail, String currentPassword, String newPassword) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        User user = userRepository.findByEmail(myEmail);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new UnauthorizedException("Incorrect current password");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public UserResponse updateName(String callerEmail, String newName) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        User user = userRepository.findByEmail(myEmail);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }
        user.setName(newName.trim());
        return toResponse(userRepository.save(user));
    }

    public UserResponse getCurrentUser(String callerEmail) {
        String myEmail = accessService.normalizeEmail(callerEmail);
        User user = userRepository.findByEmail(myEmail);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }
        return toResponse(user);
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .isOnline(user.isOnline())
                .lastSeen(toUtc(user.getLastSeen()))
                .lastMessageTime(toUtc(user.getLastMessageTime()))
                .unreadCount(user.getUnreadCount())
                .build();
    }

    private OffsetDateTime toUtc(LocalDateTime timestamp) {
        return timestamp == null ? null : timestamp.atOffset(ZoneOffset.UTC);
    }

    public static class UserAlreadyExistsException extends RuntimeException {

        public UserAlreadyExistsException(String message) {
            super(message);
        }
    }

    public static class UserNotFoundException extends RuntimeException {

        public UserNotFoundException(String message) {
            super(message);
        }
    }

    public static class InvalidOperationException extends RuntimeException {

        public InvalidOperationException(String message) {
            super(message);
        }
    }

    public static class UnauthorizedException extends RuntimeException {

        public UnauthorizedException(String message) {
            super(message);
        }
    }
}
