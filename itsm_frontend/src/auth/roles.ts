import keycloak from "./keycloak";

export const ROLES = {
    USER: 'ITSM_USER',
    AGENT: 'ITSM_AGENT',
    MANAGER: 'ITSM_MANAGER',
    ADMIN: 'ITSM_ADMIN',
} as const;

export const ALL_ROLES = [ROLES.USER, ROLES.AGENT, ROLES.MANAGER, ROLES.ADMIN];
export const STAFF_ROLES = [ROLES.AGENT, ROLES.MANAGER, ROLES.ADMIN];

/** Realm roles from the current access token (same source the backend uses). */
export const getRoles = (): string[] => keycloak.tokenParsed?.realm_access?.roles || [];

export const hasAnyRole = (...roles: string[]) => {
    const userRoles = getRoles();
    return roles.some(role => userRoles.includes(role));
};

export const isStaff = () => hasAnyRole(...STAFF_ROLES);
export const isAdmin = () => hasAnyRole(ROLES.ADMIN);
