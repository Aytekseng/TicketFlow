import type { User } from "../types";

// Database record of the logged-in user, filled after /users/sync
let currentUser: User | null = null;

export const setCurrentUser = (user: User | null) => {
    currentUser = user;
};

export const getCurrentUser = (): User | null => currentUser;

export const getCurrentUserId = (): number | null => currentUser?.id ?? null;
