import { ROLES } from "../auth/roles";

export const ROLE_LABELS: Record<string, string> = {
    [ROLES.ADMIN]: "Admin",
    [ROLES.MANAGER]: "Yönetici",
    [ROLES.AGENT]: "Destek Uzmanı",
    [ROLES.USER]: "Müşteri",
};

export const ROLE_COLORS: Record<string, string> = {
    [ROLES.ADMIN]: "bg-red-100 text-red-700 border-red-200",
    [ROLES.MANAGER]: "bg-purple-100 text-purple-700 border-purple-200",
    [ROLES.AGENT]: "bg-blue-100 text-blue-700 border-blue-200",
    [ROLES.USER]: "bg-gray-100 text-gray-700 border-gray-200",
};

/** Highest role in the given list, most privileged first. */
export const primaryRole = (roles: string[]): string =>
    [ROLES.ADMIN, ROLES.MANAGER, ROLES.AGENT, ROLES.USER].find(r => roles.includes(r)) ?? ROLES.USER;

export const roleLabel = (role: string) => ROLE_LABELS[role] ?? role;
export const roleColor = (role: string) => ROLE_COLORS[role] ?? ROLE_COLORS[ROLES.USER];
