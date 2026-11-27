package com.neevpravah.auth.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 150) String fullName,
        @Size(max = 32) String phone,
        @Size(max = 512) String avatarUrl
) {
}
