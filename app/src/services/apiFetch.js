import { getAccessToken } from '../auth/keycloak.js';

export async function apiFetch(url, options = {}, requiereAutenticacion = false) {
    const headers = new Headers(options.headers || {});

    if (requiereAutenticacion) {
        const token = await getAccessToken();
        if (!token) {
            throw new Error('Necesitás iniciar sesión para realizar esta operación.');
        }
        headers.set('Authorization', `Bearer ${token}`);
    }

    return fetch(url, { ...options, headers });
}
