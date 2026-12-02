import Keycloak from "keycloak-js";

const keycloak = new Keycloak({
    url: "http://localhost:8081",
    realm: 'itsm_realm',
    clientId: 'itsm_client'
});

export default keycloak;