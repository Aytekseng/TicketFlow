package com.aytekaksu.ticketflow.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Single source of truth for role decisions: roles are always read from the Keycloak JWT
 * of the current request (never from the local shadow user table, which may be stale).
 * Endpoint-level role checks live in @PreAuthorize; services use these helpers only for
 * role-dependent business logic (e.g. "standard users only see their own data").
 */
public class SecurityUtilsConfig {

    public static final String ROLE_USER = "ITSM_USER";
    public static final String ROLE_AGENT = "ITSM_AGENT";
    public static final String ROLE_MANAGER = "ITSM_MANAGER";
    public static final String ROLE_ADMIN = "ITSM_ADMIN";

    private SecurityUtilsConfig() {}

    /** True if the current user has at least one of the given roles. */
    public static boolean hasAnyRole(String... roleNames){
        for (String roleName : roleNames) {
            if (hasRole(roleName))
                return true;
        }
        return false;
    }

    /** Support staff = AGENT, MANAGER or ADMIN. Everyone else is treated as a standard user. */
    public static boolean isStaff(){
        return hasAnyRole(ROLE_AGENT, ROLE_MANAGER, ROLE_ADMIN);
    }

    public static boolean isAdmin(){
        return hasRole(ROLE_ADMIN);
    }

    public static String getCurrentUserKeycloakId(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication != null && authentication.getPrincipal() instanceof Jwt jwt)
            return jwt.getClaimAsString("sub");

        return null;
    }

    public static boolean hasRole(String roleName){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication == null)
            return false;

        String roleToSearch = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> auth.equals(roleToSearch));
    }
}
