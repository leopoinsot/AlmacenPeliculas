import {
    createContext,
    useCallback,
    useContext,
    useEffect,
    useMemo,
    useState
} from 'react';

import { clientId, getAccessToken, initializeKeycloak, keycloak } from './keycloak.js';

const AuthContext = createContext(null);

function obtenerRoles() {
    const rolesClaim = keycloak.tokenParsed?.resource_access?.[clientId]?.roles;
    return Array.isArray(rolesClaim) ? rolesClaim : [];
}

export function AuthProvider({ children }) {
    const [inicializado, setInicializado] = useState(false);
    const [autenticado, setAutenticado] = useState(false);
    const [error, setError] = useState(null);
    const [roles, setRoles] = useState([]);

    useEffect(() => {
        let activo = true;
        const actualizarSesion = () => {
            if (activo) {
                setAutenticado(Boolean(keycloak.authenticated));
                setRoles(obtenerRoles());
                setError(null);
            }
        };
        const cerrarSesionLocal = () => {
            if (activo) {
                setAutenticado(false);
                setRoles([]);
            }
        };
        const manejarErrorDeRenovacion = () => {
            if (activo) {
                setAutenticado(false);
                setRoles([]);
            }
        };

        keycloak.onAuthSuccess = actualizarSesion;
        keycloak.onAuthRefreshSuccess = actualizarSesion;
        keycloak.onAuthLogout = cerrarSesionLocal;
        keycloak.onAuthRefreshError = manejarErrorDeRenovacion;
        keycloak.onTokenExpired = () => {
            getAccessToken().catch((errorRenovacion) => {
                console.error('No se pudo renovar la sesión de Keycloak:', errorRenovacion);
                manejarErrorDeRenovacion();
            });
        };

        initializeKeycloak()
            .then((sesionActiva) => {
                if (activo) {
                    setAutenticado(sesionActiva);
                    setRoles(obtenerRoles());
                    setError(null);
                    setInicializado(true);
                }
            })
            .catch((errorInicio) => {
                console.error('No se pudo inicializar la autenticación con Keycloak:', errorInicio);
                if (activo) {
                    setError(errorInicio);
                    setInicializado(true);
                }
            });

        return () => {
            activo = false;
            if (keycloak.onAuthSuccess === actualizarSesion) keycloak.onAuthSuccess = undefined;
            if (keycloak.onAuthRefreshSuccess === actualizarSesion) keycloak.onAuthRefreshSuccess = undefined;
            if (keycloak.onAuthLogout === cerrarSesionLocal) keycloak.onAuthLogout = undefined;
            if (keycloak.onAuthRefreshError === manejarErrorDeRenovacion) keycloak.onAuthRefreshError = undefined;
            keycloak.onTokenExpired = undefined;
        };
    }, []);

    const usuario = keycloak.tokenParsed?.preferred_username
        || keycloak.tokenParsed?.name
        || keycloak.tokenParsed?.email
        || '';

    const tieneRol = useCallback((rol) => roles.includes(rol), [roles]);
    const tienePermiso = useCallback((permiso) => roles.includes(permiso), [roles]);
    const iniciarSesion = useCallback(async () => {
        setError(null);
        try {
            await keycloak.login({ scope: 'openid profile email' });
        } catch (errorInicio) {
            console.error('No se pudo iniciar sesión con Keycloak:', errorInicio);
            setError(errorInicio);
        }
    }, []);
    const cerrarSesion = useCallback(async () => {
        try {
            await keycloak.logout({ redirectUri: window.location.origin });
        } catch (errorCierre) {
            console.error('No se pudo cerrar sesión con Keycloak:', errorCierre);
            setError(errorCierre);
        }
    }, []);

    const valor = useMemo(() => ({
        inicializado,
        autenticado,
        error,
        usuario,
        roles,
        tieneRol,
        tienePermiso,
        iniciarSesion,
        cerrarSesion
    }), [inicializado, autenticado, error, usuario, roles, tieneRol, tienePermiso, iniciarSesion, cerrarSesion]);

    return (
        <AuthContext.Provider value={valor}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
    const contexto = useContext(AuthContext);
    if (!contexto) {
        throw new Error('useAuth debe utilizarse dentro de AuthProvider');
    }
    return contexto;
}
