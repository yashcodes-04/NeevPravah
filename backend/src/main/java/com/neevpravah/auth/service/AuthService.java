package com.neevpravah.auth.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.neevpravah.auth.dto.SyncAuthRequest;
import com.neevpravah.auth.dto.UpdateProfileRequest;
import com.neevpravah.auth.dto.UserResponse;
import com.neevpravah.auth.model.User;
import com.neevpravah.auth.repository.UserRepository;
import com.neevpravah.auth.security.FirebaseAuthFilter;
import com.neevpravah.auth.security.FirebasePrincipal;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ObjectProvider<FirebaseAuth> firebaseAuthProvider;

    public AuthService(UserRepository userRepository, ObjectProvider<FirebaseAuth> firebaseAuthProvider) {
        this.userRepository = userRepository;
        this.firebaseAuthProvider = firebaseAuthProvider;
    }

    @Transactional
    public UserResponse syncWithToken(String idToken, SyncAuthRequest request) {
        FirebaseAuth firebaseAuth = requireFirebaseAuth();
        if (idToken == null || idToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Firebase ID token is required.");
        }

        try {
            FirebaseToken decoded = firebaseAuth.verifyIdToken(idToken.trim(), true);
            FirebasePrincipal principal = FirebaseAuthFilter.toPrincipal(decoded);
            return syncPrincipal(principal, request);
        } catch (FirebaseAuthException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired Firebase ID token.");
        }
    }

    @Transactional
    public UserResponse syncPrincipal(FirebasePrincipal principal, SyncAuthRequest request) {
        User user = userRepository.findByFirebaseUid(principal.uid())
                .orElseGet(() -> {
                    User created = new User();
                    created.setFirebaseUid(principal.uid());
                    return created;
                });

        if (hasText(principal.email())) {
            user.setEmail(principal.email());
        }
        if (request != null && hasText(request.fullName())) {
            user.setFullName(request.fullName().trim());
        } else if (!hasText(user.getFullName()) && hasText(principal.name())) {
            user.setFullName(principal.name());
        }
        if (request != null && hasText(request.phone())) {
            user.setPhone(request.phone().trim());
        }
        if (!hasText(user.getAvatarUrl()) && hasText(principal.picture())) {
            user.setAvatarUrl(principal.picture());
        }
        user.setEmailVerified(principal.emailVerified());
        user.setProvider(principal.signInProvider());
        user.setLastLoginAt(OffsetDateTime.now(ZoneOffset.UTC));

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(String firebaseUid) {
        User user = userRepository.findByFirebaseUid(firebaseUid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found."));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(String firebaseUid, UpdateProfileRequest request) {
        User user = userRepository.findByFirebaseUid(firebaseUid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found."));

        if (request.fullName() != null) {
            user.setFullName(request.fullName().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().trim());
        }
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl().trim());
        }

        return UserResponse.from(userRepository.save(user));
    }

    public void revokeTokens(String firebaseUid) {
        FirebaseAuth firebaseAuth = requireFirebaseAuth();
        try {
            firebaseAuth.revokeRefreshTokens(firebaseUid);
        } catch (FirebaseAuthException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to revoke Firebase session.");
        }
    }

    private FirebaseAuth requireFirebaseAuth() {
        FirebaseAuth firebaseAuth = firebaseAuthProvider.getIfAvailable();
        if (firebaseAuth == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Firebase Admin SDK is not configured. Check backend/.env."
            );
        }
        return firebaseAuth;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
