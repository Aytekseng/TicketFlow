import { createRoot } from "react-dom/client";
import App from './App.tsx'
import './index.css'
import keycloak from "./auth/keycloak.ts";
import api from "./api/axiosInstance.ts";

keycloak.init({ onLoad: 'login-required' })
  .then((authenticated) => {
    if(!authenticated) {
      window.location.reload();
    }
    else{
      console.log("Login succesfully! Taken token:", keycloak.token);
    
      const roles = keycloak.tokenParsed?.realm_access?.roles || [];
      let mappedRole = 'ITSM_USER';
      
      if (roles.includes('ITSM_ADMIN')) mappedRole = 'ITSM_ADMIN';
      else if (roles.includes('ITSM_MANAGER')) mappedRole = 'ITSM_MANAGER';
      else if (roles.includes('ITSM_AGENT')) mappedRole = 'ITSM_AGENT';
      else if (roles.includes('ITSM_USER')) mappedRole = 'ITSM_USER';

      const safeUsername = keycloak.tokenParsed?.preferred_username 
                        || keycloak.tokenParsed?.email 
                        || keycloak.tokenParsed?.name 
                        || 'unknown_user';

      const safeFullName = keycloak.tokenParsed?.name || 'İsimsiz Kullanıcı';
      const safeEmail = keycloak.tokenParsed?.email || 'no-email@itsm.com';

      api.post('/users/sync', {
          keycloakId: keycloak.tokenParsed?.sub,
          username: safeUsername,
          email: safeEmail,
          fullName: safeFullName,
          role: mappedRole
      })
      .then(() => console.log("Shadow user synced with DB!"))
      .catch((err) => console.error("Sync error:", err));

      createRoot(document.getElementById('root')!).render(
        <App />
      )
    }
  })
  .catch((error) => {
    console.error("Failed to connecting to Keycloak server. Is docker server running?",error);
  });
