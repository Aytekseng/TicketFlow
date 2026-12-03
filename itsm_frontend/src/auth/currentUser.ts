export interface CurrentUser {
    id: number;
    keycloakId: string;
    username: string;
    fullName: string;
    email: string;
    role: string;
}

// Database record of the logged-in user, filled once after /users/sync
let currentUser: CurrentUser | null = null;

export const setCurrentUser = (user: CurrentUser | null) => {
    currentUser = user;
};

export const getCurrentUserId = (): number | null => currentUser?.id ?? null;
