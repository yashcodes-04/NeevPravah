package com.neevpravah.auth.controller;

import com.neevpravah.auth.dto.SyncAuthRequest;
import com.neevpravah.auth.dto.UpdateProfileRequest;
import com.neevpravah.auth.dto.UserResponse;
import com.neevpravah.auth.security.FirebasePrincipal;
import com.neevpravah.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Called right after Firebase sign-in. No Spring Security filter runs here.
    // Client sends the raw Firebase ID token in the request body.
    @PostMapping("/sync")
    public ResponseEntity<UserResponse> sync(@Valid @RequestBody SyncAuthRequest body) {
        UserResponse user = authService.syncWithToken(body.idToken(), body);
        return ResponseEntity.ok(user);
    }

    // Requires Authorization: Bearer <idToken>
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal FirebasePrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.uid()));
    }

    // Update display name, phone, avatar
    @PatchMapping("/me")
    public ResponseEntity<UserResponse> updateMe(
            @AuthenticationPrincipal FirebasePrincipal principal,
            @Valid @RequestBody UpdateProfileRequest body
    ) {
        return ResponseEntity.ok(authService.updateProfile(principal.uid(), body));
    }

    // Sign out — revokes all Firebase refresh tokens
    @PostMapping("/signout")
    public ResponseEntity<Map<String, String>> signOut(
            @AuthenticationPrincipal FirebasePrincipal principal
    ) {
        authService.revokeTokens(principal.uid());
        return ResponseEntity.ok(Map.of("message", "Signed out successfully."));
    }
}
