package com.chatapp.controller;

import com.chatapp.dto.ContactRequestResponse;
import com.chatapp.dto.FriendEmailRequest;
import com.chatapp.dto.FriendRequest;
import com.chatapp.dto.IdRequest;
import com.chatapp.dto.LoginRequest;
import com.chatapp.dto.RegisterRequest;
import com.chatapp.dto.UpdateNameRequest;
import com.chatapp.dto.UpdatePasswordRequest;
import com.chatapp.dto.UserResponse;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chatapp")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/adduser")
    public ResponseEntity<UserResponse> addUser(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(userService.registerUser(request));
    }

    @PostMapping("/validateuser")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) throws Exception {
        return ResponseEntity.ok(userService.authenticateUser(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Principal principal) {
        return ResponseEntity.ok(userService.getCurrentUser(principalEmail(principal)));
    }

    @PostMapping("/request")
    public ResponseEntity<?> sendFriendRequest(
            @Valid @RequestBody FriendRequest request,
            Principal principal) {
        userService.sendFriendRequest(principalEmail(principal), request.getApprover());
        return ResponseEntity.ok(Map.of("message", "Friend request sent successfully!"));
    }

    @GetMapping("/requests")
    public ResponseEntity<List<ContactRequestResponse>> getMyRequests(Principal principal) {
        return ResponseEntity.ok(userService.getPendingRequests(principalEmail(principal)));
    }

    @PostMapping("/accept")
    public ResponseEntity<?> acceptRequest(
            @Valid @RequestBody IdRequest request,
            Principal principal) {
        boolean accepted = userService.acceptRequest(principalEmail(principal), request.getId());
        return accepted
                ? ResponseEntity.ok(Map.of("message", "Friend request accepted!"))
                : ResponseEntity.badRequest().body(Map.of("message", "Invalid request"));
    }

    @GetMapping("/mycontacts")
    public ResponseEntity<List<UserResponse>> getContacts(Principal principal) {
        return ResponseEntity.ok(userService.getContacts(principalEmail(principal)));
    }

    @PostMapping("/delete-contact")
    public ResponseEntity<?> deleteContact(
            @Valid @RequestBody FriendEmailRequest request,
            Principal principal) {
        userService.deleteContact(principalEmail(principal), request.getFriend());
        return ResponseEntity.ok(Map.of("message", "Contact removed successfully"));
    }

    @PostMapping("/decline")
    public ResponseEntity<?> declineRequest(
            @Valid @RequestBody IdRequest request,
            Principal principal) {
        boolean declined = userService.declineRequest(principalEmail(principal), request.getId());
        return declined
                ? ResponseEntity.ok(Map.of("message", "Request declined"))
                : ResponseEntity.badRequest().body(Map.of("message", "Invalid request"));
    }

    @GetMapping("/status/check/{email}")
    public ResponseEntity<?> checkStatus(@PathVariable String email, Principal principal) {
        Map<String, Object> status = userService.checkStatus(principalEmail(principal), email);
        return status != null
                ? ResponseEntity.ok(status)
                : ResponseEntity.notFound().build();
    }

    @PostMapping("/update-password")
    public ResponseEntity<?> updatePassword(
            @Valid @RequestBody UpdatePasswordRequest request,
            Principal principal) {
        userService.updatePassword(
                principalEmail(principal),
                request.getCurrentPassword(),
                request.getNewPassword());
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    @PostMapping("/update-name")
    public ResponseEntity<?> updateName(
            @Valid @RequestBody UpdateNameRequest request,
            Principal principal) {
        UserResponse updated = userService.updateName(principalEmail(principal), request.getNewName());
        return ResponseEntity.ok(Map.of(
                "message", "Name updated successfully",
                "newName", updated.getName()));
    }

    private String principalEmail(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new ForbiddenException("Authentication required");
        }
        return principal.getName();
    }
}
