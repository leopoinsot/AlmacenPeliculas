import { getAccessToken } from '../auth/keycloak.js';

const configuredApiUrl = new URL(
    import.meta.env.VITE_API_URL || 'http://localhost:8080'
);
const apiBasePath = configuredApiUrl.pathname.replace(/\/+$/, '');
const apiBaseOrigin = configuredApiUrl.origin;

if (configuredApiUrl.search || configuredApiUrl.hash) {
    throw new Error('VITE_API_URL no puede incluir query strings ni fragmentos.');
}

function isLoopback(hostname) {
    return hostname === 'localhost'
        || hostname === '127.0.0.1'
        || hostname === '[::1]';
}

function assertSecureTransport(url, name) {
    if (import.meta.env.PROD && url.protocol !== 'https:' && !isLoopback(url.hostname)) {
        throw new Error(`${name} debe usar HTTPS fuera del entorno local.`);
    }
}

assertSecureTransport(configuredApiUrl, 'VITE_API_URL');

export const API_BASE_URL = `${apiBaseOrigin}${apiBasePath}`;

export class ApiResponseError extends Error {
    constructor(status) {
        const message = status === 401
            ? 'La sesión no es válida o venció. Iniciá sesión y volvé a intentar.'
            : 'No tenés permisos para realizar esta operación.';
        super(message);
        this.name = 'ApiResponseError';
        this.status = status;
    }
}

function resolveApiUrl(value) {
    const url = new URL(value, `${API_BASE_URL}/`);
    const dentroDeLaApi = !apiBasePath
        || url.pathname === apiBasePath
        || url.pathname.startsWith(`${apiBasePath}/`);

    if (url.origin !== apiBaseOrigin || !dentroDeLaApi || url.username || url.password) {
        throw new TypeError('Las peticiones solo pueden dirigirse a la API configurada.');
    }

    return url;
}

export async function apiFetch(url, options = {}, requiereAutenticacion = false) {
    const apiUrl = resolveApiUrl(url);
    const headers = new Headers(options.headers || {});

    if (requiereAutenticacion) {
        const token = await getAccessToken();
        if (!token) {
            throw new Error('Necesitás iniciar sesión para realizar esta operación.');
        }
        headers.set('Authorization', `Bearer ${token}`);
    }

    if (!requiereAutenticacion) {
        headers.delete('Authorization');
    }

    const respuesta = await fetch(apiUrl, { ...options, headers });
    if (respuesta.status === 401 || respuesta.status === 403) {
        throw new ApiResponseError(respuesta.status);
    }

    return respuesta;
}
