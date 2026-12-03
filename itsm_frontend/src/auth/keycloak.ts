import Keycloak from "keycloak-js";

const keycloak = new Keycloak({
    url: import.meta.env.VITE_KEYCLOAK_URL || "http://localhost:8081",
    realm: import.meta.env.VITE_KEYCLOAK_REALM || "itsm_realm",
    clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || "itsm_client"
});

export default keycloak;
