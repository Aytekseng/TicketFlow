import axios from "axios";
import keycloak from "../auth/keycloak";

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8082/api/v1"
});

// Refresh the access token if it expires within 30 seconds, then attach it
api.interceptors.request.use(async (config) => {
    if (keycloak.authenticated) {
        try {
            await keycloak.updateToken(30);
        } catch {
            keycloak.login();
            return Promise.reject(new Error("Session expired"));
        }
        config.headers["Authorization"] = `Bearer ${keycloak.token}`;
    }
    return config;
});

// Token rejected by the backend: start a new login
api.interceptors.response.use(
    (response) => response,
    (error) => {
        if (error.response?.status === 401) {
            keycloak.login();
        }
        return Promise.reject(error);
    }
);

/** Returns the backend's error message, or the given fallback text. */
export const getErrorMessage = (err: unknown, fallback: string): string => {
    if (axios.isAxiosError<{ message?: string }>(err)) {
        return err.response?.data?.message || fallback;
    }
    return fallback;
};

export default api;
