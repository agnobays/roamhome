package app.roamhome.security;

import app.roamhome.identity.UserRole;

import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String email,
        String fullName,
        Set<UserRole> roles
) {
    public boolean hasRole(UserRole role) {
        return roles.contains(role);
    }
}
