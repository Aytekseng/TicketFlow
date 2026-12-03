import { createRoot } from "react-dom/client";
import App from './App.tsx'
import './index.css'
import keycloak from "./auth/keycloak.ts";
import api from "./api/axiosInstance.ts";
import { setCurrentUser } from "./auth/currentUser.ts";

const syncUser = () => {
  const token = keycloak.tokenParsed;
  const roles: string[] = token?.realm_access?.roles || [];
  const role = ['ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT'].find(r => roles.includes(r)) || 'ITSM_USER';

  // The backend takes identity from the token; the body is only a fallback
  return api.post('/users/sync', {
    keycloakId: token?.sub,
    username: token?.preferred_username || token?.email || 'unknown_user',
    email: token?.email || 'no-email@itsm.com',
    fullName: token?.name || token?.preferred_username || 'İsimsiz Kullanıcı',
    role
  });
};

keycloak.onTokenExpired = () => {
  keycloak.updateToken(30).catch(() => keycloak.login());
};

keycloak.init({ onLoad: 'login-required' })
  .then(async (authenticated) => {
    if (!authenticated) {
      window.location.reload();
      return;
    }
    // Render only after the shadow user exists, so the first API calls find it
    try {
      const response = await syncUser();
      setCurrentUser(response.data.data);
    } catch (err) {
      console.error("User sync failed:", err);
    }
    createRoot(document.getElementById('root')!).render(<App />);
  })
  .catch((error) => {
    console.error("Could not connect to Keycloak. Is the Docker stack running?", error);
  });
