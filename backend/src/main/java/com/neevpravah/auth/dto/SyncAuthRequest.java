package com.neevpravah.auth.dto;

import jakarta.validation.constraints.Size;

public record SyncAuthRequest(
        String idToken,
        @Size(max = 150) String fullName,
        @Size(max = 32) String phone
) {
}
