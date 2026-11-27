package com.neevpravah.auth.security;

public record FirebasePrincipal(
        String uid,
        String email,
        String name,
        String picture,
        boolean emailVerified,
        String signInProvider
) {
}
