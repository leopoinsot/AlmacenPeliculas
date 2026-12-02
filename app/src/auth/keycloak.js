import Keycloak from 'keycloak-js';

export const clientId = import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'almacen-frontend';
const keycloakUrl = new URL(import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:9090');

function isLoopback(hostname) {
    return hostname === 'localhost'
        || hostname === '127.0.0.1'
        || hostname === '[::1]';
}

if (import.meta.env.PROD && keycloakUrl.protocol !== 'https:' && !isLoopback(keycloakUrl.hostname)) {
    throw new Error('VITE_KEYCLOAK_URL debe usar HTTPS fuera del entorno local.');
}

export const keycloak = new Keycloak({
    url: keycloakUrl.toString().replace(/\/$/, ''),
    realm: import.meta.env.VITE_KEYCLOAK_REALM || 'almacen-peliculas',
    clientId
});

let initialization;

export function initializeKeycloak() {
    if (!initialization) {
        initialization = keycloak.init({
            onLoad: 'check-sso',
            pkceMethod: 'S256',
            silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
            checkLoginIframe: false
        });
    }
    return initialization;
}

export async function getAccessToken() {
    if (!keycloak.authenticated) {
        return null;
    }

    await keycloak.updateToken(30);
    return keycloak.token;
}
